// Five columns per glyph, top pixel first (bit zero). Only panel characters.
fn glyph(c: u8) -> [u8; 5] {
    match c {
        b'0' => [62, 81, 73, 69, 62],
        b'1' => [0, 66, 127, 64, 0],
        b'2' => [98, 81, 73, 73, 70],
        b'3' => [34, 65, 73, 73, 54],
        b'4' => [24, 20, 18, 127, 16],
        b'5' => [39, 69, 69, 69, 57],
        b'6' => [60, 74, 73, 73, 48],
        b'7' => [1, 113, 9, 5, 3],
        b'8' => [54, 73, 73, 73, 54],
        b'9' => [6, 73, 73, 41, 30],
        b'A' => [126, 9, 9, 9, 126],
        b'B' => [127, 73, 73, 73, 54],
        b'C' => [62, 65, 65, 65, 34],
        b'D' => [127, 65, 65, 34, 28],
        b'E' => [127, 73, 73, 73, 65],
        b'F' => [127, 9, 9, 9, 1],
        b'H' => [127, 8, 8, 8, 127],
        b'I' => [0, 65, 127, 65, 0],
        b'K' => [127, 8, 20, 34, 65],
        b'L' => [127, 64, 64, 64, 64],
        b'M' => [127, 2, 12, 2, 127],
        b'N' => [127, 4, 8, 16, 127],
        b'O' => [62, 65, 65, 65, 62],
        b'P' => [127, 9, 9, 9, 6],
        b'R' => [127, 9, 25, 41, 70],
        b'S' => [38, 73, 73, 73, 50],
        b'T' => [1, 1, 127, 1, 1],
        b'U' => [63, 64, 64, 64, 63],
        b'V' => [31, 32, 64, 32, 31],
        b'W' => [127, 32, 24, 32, 127],
        b'Y' => [3, 4, 120, 4, 3],
        b'k' => [127, 16, 40, 68, 0],
        b'm' => [124, 4, 120, 4, 120],
        b'h' => [127, 8, 4, 4, 120],
        b'/' => [32, 16, 8, 4, 2],
        b'-' => [8; 5],
        b' ' => [0; 5],
        _ => [127; 5],
    }
}

// Six 8-pixel rows of 120 columns, one byte per vertical strip.
#[no_mangle]
pub extern "C" fn rally_bitmap(text: &[u8; 128], out: &mut [u8; 720], grant: u32) -> u32 {
    if grant != 1 {
        return 0;
    }
    let mut i = 0;
    let mut column = 0;
    for cell in out.chunks_exact_mut(6) {
        let c = if column != 0 && i < text.len() && text[i] != b'\n' {
            i += 1;
            text[i - 1]
        } else {
            b' '
        };
        let g = glyph(c);
        cell[0] = g[0];
        cell[1] = g[1];
        cell[2] = g[2];
        cell[3] = g[3];
        cell[4] = g[4];
        cell[5] = 0;
        column += 1;
        if column == 20 {
            column = 0;
            i += 1;
        }
    }
    720
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn raster_coverage_and_layout() {
        for line in include_str!("frames.txt").lines() {
            let (_, expected) = line.split_once(' ').unwrap();
            let rows = expected.split_terminator('|');
            assert_eq!(rows.clone().count(), 6);
            for row in rows {
                assert!(row.len() <= 19);
                assert!(row.bytes().all(|c| glyph(c) != [127; 5]));
            }
        }
        let mut text = [b'\n'; 128];
        text[0] = b'A';
        let mut pixels = [0xff; 720];
        assert_eq!(rally_bitmap(&text, &mut pixels, 0), 0);
        assert_eq!(pixels, [0xff; 720]);
        assert_eq!(rally_bitmap(&text, &mut pixels, 1), 720);
        assert_eq!(&pixels[..6], &[0; 6]);
        assert_eq!(&pixels[6..11], &glyph(b'A'));
        assert!(pixels[11..].iter().all(|b| *b == 0));
    }
}
