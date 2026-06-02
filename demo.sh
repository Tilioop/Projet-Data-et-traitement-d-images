#!/bin/bash
# Compile et lance la démo de reconnaissance faciale
# Usage : ./demo.sh [chemin/vers/image.jpg]
# Depuis le dossier du projet :
#  ./demo.sh                                                    tests prédéfinis
#  ./demo.sh Tests/ImagesTest1/Aaron_Eckhart_0001.jpg           image au choix


set -e
cd "$(dirname "$0")"

echo ">>> Compilation..."
javac -d bin src/tools/MathsTools.java src/tools/ImageTools.java src/app/Image.java src/app/Person.java src/app/DataSet.java src/app/FaceRecognizer.java src/app/Main.java
echo ">>> OK"
echo ""

java -cp bin app.Main "$@"
