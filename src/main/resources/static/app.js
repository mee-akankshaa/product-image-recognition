const MAX_BYTES = 5 * 1024 * 1024;
const MAX_SIDE = 1600; // vision models downscale anyway; smaller uploads are faster
const SOURCE_LIMIT = 25 * 1024 * 1024; // phone photos are often over 5 MB before resizing
const TYPES = ["image/jpeg", "image/png", "image/gif", "image/webp"];

let isLocalModel = false;

const $ = (id) => document.getElementById(id);
const fileInput = $("file");
const dropzone = $("dropzone");
const preview = $("preview");
const analyseBtn = $("analyse");
const resetBtn = $("reset");

let selected = null;

function show(state) {
  for (const id of ["empty", "loading", "error", "output"]) {
    $(id).hidden = id !== state;
  }
}

function showError(message) {
  $("error").textContent = message;
  show("error");
}

// Shrinks large photos in the browser so they fit the upload limit and send faster.
// GIFs and small images are sent unchanged.
async function shrink(file) {
  if (file.type === "image/gif") return file;
  const bitmap = await createImageBitmap(file);
  const scale = Math.min(1, MAX_SIDE / Math.max(bitmap.width, bitmap.height));
  if (scale === 1 && file.size <= MAX_BYTES) {
    bitmap.close();
    return file;
  }
  const canvas = document.createElement("canvas");
  canvas.width = Math.round(bitmap.width * scale);
  canvas.height = Math.round(bitmap.height * scale);
  canvas.getContext("2d").drawImage(bitmap, 0, 0, canvas.width, canvas.height);
  bitmap.close();
  const blob = await new Promise((resolve) => canvas.toBlob(resolve, "image/jpeg", 0.9));
  return blob ? new File([blob], file.name.replace(/\.\w+$/, "") + ".jpg", { type: "image/jpeg" }) : file;
}

async function select(file) {
  if (!file) return;
  if (!TYPES.includes(file.type)) {
    showError("Unsupported file. Upload a JPEG, PNG, GIF or WEBP image.");
    return;
  }
  if (file.size > SOURCE_LIMIT || (file.type === "image/gif" && file.size > MAX_BYTES)) {
    showError("Image is too large. Maximum size is 5 MB.");
    return;
  }
  try {
    file = await shrink(file);
  } catch {
    showError("Could not read this image. Try another file.");
    return;
  }
  if (file.size > MAX_BYTES) {
    showError("Image is too large. Maximum size is 5 MB.");
    return;
  }
  selected = file;
  if (preview.src) URL.revokeObjectURL(preview.src);
  preview.src = URL.createObjectURL(file);
  preview.hidden = false;
  $("placeholder").hidden = true;
  analyseBtn.disabled = false;
  resetBtn.hidden = false;
  show("empty");
}

function reset() {
  selected = null;
  fileInput.value = "";
  if (preview.src) URL.revokeObjectURL(preview.src);
  preview.removeAttribute("src");
  preview.hidden = true;
  $("placeholder").hidden = false;
  analyseBtn.disabled = true;
  resetBtn.hidden = true;
  show("empty");
}

function render(r) {
  const kind = $("kind");
  kind.textContent = r.isProduct ? "Product identified" : "No clear product";
  kind.classList.toggle("muted", !r.isProduct);
  $("name").textContent = r.productName || "Unknown";
  $("brand").textContent = r.brand || "Unknown";
  $("category").textContent = r.category || "Unknown";

  const pct = Math.round(Math.min(Math.max(Number(r.confidence) || 0, 0), 1) * 100);
  $("confText").textContent = `${pct}%`;
  $("confBar").style.width = "0";
  requestAnimationFrame(() => ($("confBar").style.width = `${pct}%`));

  $("description").textContent = r.description || "";

  const features = $("features");
  features.replaceChildren(
    ...(r.features?.length ? r.features : ["None noted"]).map((f) => {
      const li = document.createElement("li");
      li.textContent = f;
      return li;
    })
  );

  const tags = $("tags");
  tags.replaceChildren(
    ...(r.tags || []).map((t) => {
      const span = document.createElement("span");
      span.textContent = t;
      return span;
    })
  );
  show("output");
}

async function analyse() {
  if (!selected) return;
  analyseBtn.disabled = true;
  show("loading");
  try {
    const body = new FormData();
    body.append("image", selected);
    const res = await fetch("/api/recognize", { method: "POST", body });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) throw new Error(data.detail || `Request failed (${res.status}).`);
    render(data);
  } catch (err) {
    showError(err.message || "Something went wrong. Please try again.");
  } finally {
    analyseBtn.disabled = !selected;
  }
}

fetch("/api/info")
  .then((r) => (r.ok ? r.json() : null))
  .then((info) => {
    if (!info) return;
    $("model").textContent = ` · ${info.provider}: ${info.model}`;
    isLocalModel = info.provider.startsWith("Ollama");
    $("loadingHint").textContent = isLocalModel
      ? "Running on a local model. This can take a minute or more without a GPU."
      : "";
  })
  .catch(() => {});

fileInput.addEventListener("change", () => select(fileInput.files[0]));
analyseBtn.addEventListener("click", analyse);
resetBtn.addEventListener("click", reset);

["dragenter", "dragover"].forEach((e) =>
  dropzone.addEventListener(e, (ev) => {
    ev.preventDefault();
    dropzone.classList.add("over");
  })
);
["dragleave", "drop"].forEach((e) =>
  dropzone.addEventListener(e, (ev) => {
    ev.preventDefault();
    dropzone.classList.remove("over");
  })
);
dropzone.addEventListener("drop", (ev) => select(ev.dataTransfer.files[0]));
