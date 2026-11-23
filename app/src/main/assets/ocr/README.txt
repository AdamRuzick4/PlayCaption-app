Modely PP-OCRv6 pro ⚙ Nastavení → Výkonné → Typ čtečky (jen pro testování, nejsou v gitu).

Sem patří (přesně tyto názvy):
  PP-OCRv6_rec_tiny.onnx
  PP-OCRv6_rec_small.onnx
Volitelně:
  ppocrv6_dict.txt / ppocrv6_tiny_dict.txt  (slovník znaků – jen když ho model nemá v sobě;
  verze od RapidOCR ho v sobě mají, oficiální „inference.onnx“ od PaddlePaddle ne)

Zdroj: RapidOCR (ONNX převod oficiálních modelů PaddleOCR, licence Apache-2.0).
Když tu model chybí, aplikace ho v nabídce ukáže šedě („chybí“) a čte ML Kit jako dřív.
