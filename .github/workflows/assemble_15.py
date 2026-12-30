from pathlib import Path
import base64
import io
import shutil
import subprocess
import tarfile

tmp = Path(".release-tmp")
parts = sorted(tmp.glob("bundle.part*"))
if not parts:
    raise SystemExit("No bundle parts found")
chunks = [p.read_text(encoding="ascii").strip() for p in parts]
# Repair one dropped pair of characters in the uploaded first chunk.
if chunks and chunks[0].count("158q216G") == 1:
    chunks[0] = chunks[0].replace("158q216G", "158q21616G", 1)
data = base64.b64decode("".join(chunks))
with tarfile.open(fileobj=io.BytesIO(data), mode="r:gz") as tar:
    try:
        tar.extractall(".", filter="data")
    except TypeError:
        tar.extractall(".")
subprocess.run(["git", "apply", ".release-tmp/clickgui.patch"], check=True)
(tmp / "clickgui.patch").unlink()
shutil.rmtree(tmp, ignore_errors=True)
subprocess.run(["python3", ".github/workflows/patch_docs_15.py"], check=True)
for name in ["WidgetEditorBase.java", "WidgetEditorRightPanel.java", "WidgetEditorScreen.java", "WidgetEditorView.java"]:
    p = Path("src/main/java/com/ghostclient/widgets") / name
    if p.exists():
        p.unlink()
print("Applied WR4ITH 1.5 bundle")
