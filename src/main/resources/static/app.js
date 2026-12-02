const MAX_BYTES = 5 * 1024 * 1024;
const TYPES = ["image/jpeg", "image/png", "image/gif", "image/webp"];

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

function select(file) {
  if (!file) return;
  if (!TYPES.includes(file.type)) {
    showError("Unsupported file. Upload a JPEG, PNG, GIF or WEBP image.");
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
