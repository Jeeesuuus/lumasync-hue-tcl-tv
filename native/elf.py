"""Emballe le .text d'un objet ARM en executable statique (pas d'editeur de liens ELF sur ce Mac)."""
import struct, sys
o = open(sys.argv[1], 'rb').read()
shoff, = struct.unpack_from('<I', o, 32); n, istr = struct.unpack_from('<HH', o, 48)
S = [struct.unpack_from('<10I', o, shoff + 40 * i) for i in range(n)]
nom = lambda s: o[S[istr][4] + s[0]:].split(b'\0')[0].decode()
code = None
for s in S:
    if s[2] & 2 and s[5] and s[1] != 0x70000001:          # section chargee en memoire (hors tables d'exception)
        if nom(s) != '.text': sys.exit('section inattendue : ' + nom(s))
        code = o[s[4]:s[4] + s[5]]
    if s[1] in (4, 9) and s[5] and nom(S[s[7]]) == '.text': sys.exit('relocation non resolue dans .text')
base, tete = 0x10000, 84
elf = b'\x7fELF\1\1\1' + bytes(9) + struct.pack('<HHIIIIIHHHHHH', 2, 40, 1, base + tete, 52, 0, 0x05000000, 52, 32, 1, 0, 0, 0)
elf += struct.pack('<8I', 1, 0, base, base, tete + len(code), tete + len(code), 5, 0x1000)
open(sys.argv[2], 'wb').write(elf + code)
