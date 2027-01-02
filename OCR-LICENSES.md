# OCR third-party notices

The Russian offline OCR engine uses Tesseract4Android 4.9.0, which wraps Tesseract OCR and Leptonica for Android. The project is distributed under Apache License 2.0; its native dependencies retain their respective upstream licenses.

The bundled Russian recognition model is `rus.traineddata` from the official `tesseract-ocr/tessdata_fast` repository at commit `88169441a5a6de8aa40939d709b3db1ab4270774`. The model repository is licensed under Apache License 2.0. The model is downloaded during the Android build and included in the APK; runtime recognition uses the app-private copy and does not make network requests.

Upstream:
- Tesseract4Android: https://github.com/adaptech-cz/Tesseract4Android
- Tesseract fast language models: https://github.com/tesseract-ocr/tessdata_fast
- Tesseract model documentation: https://tesseract-ocr.github.io/tessdoc/Data-Files
