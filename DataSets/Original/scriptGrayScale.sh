mkdir -p grayscale_output

for i in {0..18}; do
    mkdir -p "grayscale_output/$i"
    for img in "$i"/*.jpg; do
        if [ -f "$img" ]; then
            convert "$img" -colorspace Gray "grayscale_output/$img"
        fi
    done
done
