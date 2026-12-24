// Approximate row-major 4 bpp PowerVR-style texture previews, not a hardware decoder.
#include <stdint.h>
#include <stdlib.h>

typedef struct { unsigned char c[2][4]; } Block;

static int scale(int value, int bits) {
    int mask = (1 << bits) - 1;
    return (value & mask) * 255 / mask;
}

int preview(const unsigned char *data, size_t size, int w, int h, unsigned char *rgba) {
    if (w < 4 || h < 4 || w > 4096 || h > 4096 || w%4 || h%4 ||
        size != (size_t)w*h/2) return 0;
    int nx = w/4, ny = h/4;
    Block *blocks = malloc(sizeof(Block)*nx*ny);
    if (!blocks) return 0;
    for (int i=0; i<nx*ny; ++i) {
        for (int b=0; b<2; ++b) {
            const unsigned char *p = data+i*8+4+b*2;
            int word = p[0] | p[1]<<8;
            int solid = word >> 15;
            unsigned char *c = blocks[i].c[b];
            c[0] = scale(word >> (solid ? 10 : 8), solid ? 5 : 4);
            c[1] = scale(word >> (solid ? 5 : 4), solid ? 5 : 4);
            c[2] = scale(word >> (1-b), (solid ? 4 : 3)+b);
            c[3] = solid ? 255 : ((word >> 12) & 7)*32;
        }
    }
    const int weight[2][4] = {{0,3,5,8},{0,4,4,8}};
    for (int y=0;y<h;y++) for (int x=0;x<w;x++) {
        const unsigned char *p = data+8*(y/4*nx+x/4);
        int mode=p[4]&1, m=(p[y%4]>>(2*(x%4)))&3, mix=weight[mode][m];
        int u=(x+2)%4, v=(y+2)%4;
        int left=(x+2)/4-1, top=(y+2)/4-1;
        int lo=left<0?0:left, hi=left+1<nx?left+1:nx-1;
        int a=(top<0?0:top)*nx, b=(top+1<ny?top+1:ny-1)*nx;
        for (int k=0;k<4;k++) {
            int value=0;
            for (int j=0;j<2;j++) {
                int row0=blocks[a+lo].c[j][k]*(4-u)+blocks[a+hi].c[j][k]*u;
                int row1=blocks[b+lo].c[j][k]*(4-u)+blocks[b+hi].c[j][k]*u;
                value+=(row0*(4-v)+row1*v)*(j?mix:8-mix);
            }
            *rgba++=(mode && m==2 && k==3)?0:value/128;
        }
    }
    free(blocks);
    return 1;
}
