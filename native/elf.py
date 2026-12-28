"""Wraps the .text of an ARM object into a static executable (avoids the NDK)."""
import struct, sys
o = open(sys.argv[1], 'rb').read()
shoff, = struct.unpack_from('<I', o, 32); n, istr = struct.unpack_from('<HH', o, 48)
S = [struct.unpack_from('<10I', o, shoff + 40 * i) for i in range(n)]
name = lambda s: o[S[istr][4] + s[0]:].split(b'\0')[0].decode()
code = None
for s in S:
    if s[2] & 2 and s[5] and s[1] != 0x70000001:          # section loaded in memory (exception tables excluded)
        if name(s) != '.text': sys.exit('unexpected section: ' + name(s))
        code = o[s[4]:s[4] + s[5]]
    if s[1] in (4, 9) and s[5] and name(S[s[7]]) == '.text': sys.exit('unresolved relocation in .text')
base, head = 0x10000, 116
elf = b'\x7fELF\1\1\1' + bytes(9) + struct.pack('<HHIIIIIHHHHHH', 2, 40, 1, base + head, 52, 0, 0x05000000, 52, 32, 2, 0, 0, 0)
elf += struct.pack('<8I', 1, 0, base, base, head + len(code), head + len(code), 5, 0x1000)
elf += struct.pack('<8I', 0x6474e551, 0, 0, 0, 0, 0, 6, 16)   # PT_GNU_STACK: without it, all the memory of the program and of its children becomes executable, and SELinux refuses it without root
open(sys.argv[2], 'wb').write(elf + code)
