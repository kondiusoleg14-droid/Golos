set -e
R=https://github.com/k2-fsa/sherpa-onnx/releases/download
M=sherpa-onnx-nemo-ctc-punct-giga-am-v3-russian-2025-12-16
mkdir -p app/libs app/src/main/assets/model
curl -fL $R/v2.0.4/sherpa-onnx-2.0.4.aar -o app/libs/sherpa-onnx.aar
curl -fL $R/asr-models/$M.tar.bz2 | tar xj
cp $M/model.int8.onnx $M/tokens.txt app/src/main/assets/model/
