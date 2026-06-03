mkdir -p resized

for i in {0..18}; do
    mkdir -p "resized/$i"
    for img in "$i"/*.jpg; do
        if [ -f "$img" ]; then
            nom="$(basename "$img")"
            convert "$img" -resize 250x333 "resized/$i/$nom"
        fi
    done
done
