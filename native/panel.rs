#![no_std]
pub mod raster;

// Synthetic snapshot only. No OEM layout or OS interfaces.
#[no_mangle]
pub extern "C" fn rally_probe(x: u32) -> u32 {
    x.rotate_left(8) ^ 0x5a
}

struct Screen<'a> {
    bytes: &'a mut [u8; 128],
    used: usize,
}

impl Screen<'_> {
    fn put(&mut self, b: u8) {
        if let Some(slot) = self.bytes.get_mut(self.used) {
            // Keep the freestanding object independent of libc bulk copies.
            unsafe { core::ptr::write_volatile(slot, b) };
            self.used += 1;
        }
    }

    fn text(&mut self, s: &[u8]) {
        let mut i = 0;
        while i < s.len() {
            let b = s[i];
            i += 1;
            self.put(b);
        }
    }

    fn number(&mut self, n: i32) {
        if n < 0 {
            self.put(b'-');
        }
        let x = n.unsigned_abs();
        if x >= 100 {
            self.put(b'0' + (x / 100) as u8);
        }
        if x >= 10 {
            self.put(b'0' + (x / 10 % 10) as u8);
        }
        self.put(b'0' + (x % 10) as u8);
    }

    fn available(&mut self, quality: u8) -> bool {
        match quality {
            0 => self.text(b"UNKNOWN"),
            1 => return true,
            2 => self.text(b"STALE"),
            _ => self.text(b"INVALID"),
        }
        false
    }

    fn fluid(&mut self, quality: u8, raw: u8) {
        if self.available(if raw == 255 && quality == 1 { 3 } else { quality }) {
            self.number(raw as i32 - 40);
            self.text(b" C");
        }
    }
}

/// Caller provides disjoint input and output buffers. Returns ASCII byte count.
#[no_mangle]
pub extern "C" fn rally_render(input: &[u8; 11], out: &mut [u8; 128], display_grant: u32) -> u32 {
    // A simulator grant is valid only for this frame. Never assume display ownership.
    if display_grant != 1 {
        return 0;
    }
    let mut screen = Screen { bytes: out, used: 0 };
    screen.text(b"RALLY / SIMULATION\nOIL      ");
    screen.fluid(input[0], input[1]);
    screen.text(b"\nCOOLANT  ");
    screen.fluid(input[2], input[3]);
    screen.text(b"\nSPEED    ");
    let speed = u16::from_be_bytes([input[5], input[6]]);
    if screen.available(if input[4] == 1 && speed == u16::MAX { 3 } else { input[4] }) {
        screen.number((speed / 100) as i32);
        screen.text(b" km/h");
    }
    screen.text(b"\nREVERSE  ");
    if screen.available(input[7]) {
        screen.text(match input[8] {
            0 => b"NO",
            1 => b"YES",
            _ => b"INVALID",
        });
    }
    screen.text(b"\nECO      ");
    if screen.available(input[9]) {
        screen.text(match input[10] {
            0 => b"OFF",
            1 => b"ENABLED",
            2 => b"STANDBY",
            3 => b"FAULT",
            _ => b"INVALID",
        });
    }
    screen.put(b'\n');
    screen.used as u32
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn golden_frames() {
        for line in include_str!("frames.txt").lines() {
            let (hex, expected) = line.split_once(' ').unwrap();
            let mut input = [0; 11];
            assert_eq!(hex.len(), 22);
            for (i, b) in input.iter_mut().enumerate() {
                *b = u8::from_str_radix(&hex[2 * i..2 * i + 2], 16).unwrap();
            }
            let mut out = [0xaa; 128];
            for grant in [0, 2, u32::MAX] {
                assert_eq!(rally_render(&input, &mut out, grant), 0);
                assert_eq!(out, [0xaa; 128]);
            }
            let n = rally_render(&input, &mut out, 1) as usize;
            assert!(out[n..].iter().all(|x| *x == 0xaa));
            for b in &mut out[..n] {
                if *b == b'\n' { *b = b'|'; }
            }
            assert_eq!(&out[..n], expected.as_bytes());
        }
    }
}
