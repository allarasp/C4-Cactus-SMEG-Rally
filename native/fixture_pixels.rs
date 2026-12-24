use std::io::{self, Write};

// Host oracle for byte-for-byte comparison with emulated PowerPC screen memory.
fn main() -> io::Result<()> {
    let mut out = io::stdout().lock();
    for frame in include_str!("frames.txt").lines() {
        let (_, expected) = frame.split_once(' ').unwrap();
        let mut text = [0; 128];
        for (i, b) in expected.bytes().enumerate() {
            text[i] = if b == b'|' { b'\n' } else { b };
        }
        let mut pixels = [0; 720];
        assert_eq!(rally::raster::rally_bitmap(&text, &mut pixels, 1), 720);
        out.write_all(&pixels)?;
    }
    Ok(())
}
