Modely PP-OCRv6 pro ⚙ Nastavení → Výkonné → Typ čtečky (jen pro testování, nejsou v gitu).

Sem patří (přesně tyto názvy):
  PP-OCRv6_rec_tiny.onnx
  PP-OCRv6_rec_small.onnx
  PP-OCRv6_rec_medium.onnx   (volitelný, ~77 MB, zkušební)
Volitelně:
  ppocrv6_dict.txt / ppocrv6_tiny_dict.txt  (slovník znaků – jen když ho model nemá v sobě;
  verze od RapidOCR ho v sobě mají, oficiální „inference.onnx“ od PaddlePaddle ne)

Zdroj: RapidOCR (ONNX převod oficiálních modelů PaddleOCR, licence Apache-2.0).
Když tu model chybí, aplikace ho v nabídce ukáže šedě („chybí“) a čte ML Kit jako dřív.

Stažení (zrcadlo RapidOCR v3.9.2 na Hugging Face, DjB314/RapidOCR):
  v3.9.2/onnx/PP-OCRv6/rec/PP-OCRv6_rec_medium.onnx   76 629 984 B
  SHA-256 eef444829dbbe18d7fea59a3f6eb75647518d2b3a9568d27c92e42940204894b
