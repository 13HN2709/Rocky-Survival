"""CI CPU smoke only: verify pinned graph accepts normalized image inputs.
Synthetic input is not a known plant and no species correctness is asserted.
"""
import numpy as np
import onnxruntime as ort
from pathlib import Path
path=Path("app/src/main/assets/plantnet/model.onnx")
opt=ort.SessionOptions()
opt.intra_op_num_threads=4
session=ort.InferenceSession(str(path),sess_options=opt,providers=["CPUExecutionProvider"])
x=np.zeros((1,3,512,512),dtype=np.float32)
y=np.linspace(-2,2,512,dtype=np.float32)[None,None,None,:]
a=session.run(["logits"],{"pixel_values":x})[0]
b=session.run(["logits"],{"pixel_values":np.broadcast_to(y,x.shape).copy()})[0]
assert a.shape==b.shape==(1,7806)
assert np.isfinite(a).all() and np.isfinite(b).all()
assert np.max(np.abs(a-b))>1.e-5
print("ONNX CPU smoke: 7806 finite scores for each of two distinct synthetic tensors. No species identification claim.")
