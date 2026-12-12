"""Rewrites an access transformer written with Mojang member names to SRG names (Forge 1.20.1 applies ATs in SRG).
Usage: at_to_srg.py <srg_to_official.tsrg> <in.cfg> <out.cfg>. Entries with no 1.20.1 member are dropped and listed."""
import re, sys
tsrg, src, out = sys.argv[1:4]
fields, methods, cls = {}, {}, None
for line in open(tsrg, encoding='utf-8'):
    if not line.startswith('\t'):
        cls = line.split()[0]; continue
    if line.startswith('\t\t'): continue
    p = line.split()
    if len(p) == 2: fields[(cls, p[1])] = p[0]
    elif len(p) == 3: methods.setdefault((cls, p[2], p[1]), p[0])
res, dropped = [], []
for line in open(src, encoding='utf-8'):
    s = line.strip()
    if not s or s.startswith('#'): res.append(line.rstrip('\n')); continue
    m = re.match(r'(\S+)\s+(\S+)(?:\s+(\w+|<init>)(\(.*?\)\S*)?)?(\s*#.*)?$', s)
    acc, c, member, desc, _ = m.groups()
    owner = c.replace('.', '/')
    if member is None or member == '<init>': res.append(s); continue
    srg = methods.get((owner, member, desc)) if desc else fields.get((owner, member))
    if srg is None and owner and not desc and (owner, member) not in fields:
        dropped.append(s); continue
    if srg is None: dropped.append(s); continue
    res.append(f'{acc} {c} {srg}{desc or ""} # {member}')
open(out, 'w', encoding='utf-8', newline='\n').write('\n'.join(res) + '\n')
print(len(dropped), 'dropped:'); print('\n'.join(dropped))
