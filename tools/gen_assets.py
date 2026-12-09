#!/usr/bin/env python3
"""Convert Macaw's Doors / Fences and Walls / Paths and Pavings / Trapdoors (1.20.1 Forge jars, MIT) into
1.12.2 resources for Macaw's Legacy (modid mcwlegacy).

Input : ~/mc-mods/_macaw-reference/x   (unzipped mcw-*-mc1.20.1forge.jar assets + data)
        ~/mc-mods/_macaw-reference/dec (vineflower output of the same jars; BlockInit/ItemInit give the block classes)
        ~/mc-mods/_macaw-reference/mc112 (1.12.2 client jar models, for the few vanilla template parents)
Output: src/main/resources/assets/mcwlegacy/...  blockstates (all multipart), flattened models, textures, lang,
        sounds, recipes, blocks.tsv (block table read by the mod), ingredients.json, stonecutting.json
"""
import json, os, re, shutil, glob
from pathlib import Path

REF = Path(os.path.expanduser('~/mc-mods/_macaw-reference'))
X, DEC, MC = REF / 'x', REF / 'dec', REF / 'mc112/assets/minecraft/models'
ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / 'src/main/resources'
OUT = RES / 'assets/mcwlegacy'
NS = {'mcwdoors': 'doors', 'mcwfences': 'fences', 'mcwpaths': 'paths', 'mcwtrpdoors': 'trapdoors'}
DECDIR = {'mcwdoors': 'mcw-doors-1.1.5-mc1.20.1forge', 'mcwfences': 'mcw-mcwfences-1.2.1-mc1.20.1forge',
          'mcwpaths': 'mcw-mcwpaths-1.1.1-mc1.20.1forge', 'mcwtrpdoors': 'mcw-trapdoors-1.1.5-mc1.20.1forge'}
WOODS = ['dark_oak', 'oak', 'spruce', 'birch', 'jungle', 'acacia', 'crimson', 'warped', 'mangrove', 'cherry', 'bamboo']
IRON_SET = 'f_271132_'   # BlockSetType.IRON in 1.20.1 (metal doors/trapdoors: redstone only)


def rd(p): return json.loads(Path(p).read_text())


def wr(p, obj):
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(obj, separators=(',', ':')) + '\n')


# ------------------------------------------------------------ block table (from the real BlockInit/ItemInit code)
def item_classes(ns):
    s = (DEC / DECDIR[ns] / f'com/{ns}/kikoz/init/ItemInit.java').read_text()
    return {m.group(1): m.group(2) for m in re.finditer(r'register\(\s*"([a-z0-9_]+)",\s*\(\)\s*->\s*new (\w+)\(', s)}


def material(name, cls, st):
    if 'hedge' in name: return 'leaves'
    if st == IRON_SET or re.search(r'metal|iron|jail|garage', name): return 'metal'
    if re.match(r'(dirt|podzol|mycelium|grass|coarse|rooted|mud)_path', name): return 'ground'
    if re.match(r'(sand|red_sand|gravel)_path', name): return 'sand'
    if any(name.startswith(w + '_') for w in WOODS) and not name.startswith('dark_prismarine') or 'wooden' in name \
            or cls in ('JapaneseDoors', 'StableDoor', 'TrapDoorBlock', 'DoorBlock'):
        return 'wood'
    return 'stone'


KIND = {'DoorBlock': 'door', 'JapaneseDoors': 'japanese', 'StableDoor': 'stable', 'GarageDoor': 'garage',
        'TrapDoorBlock': 'trapdoor', 'FenceBlock': 'fence', 'FenceHitbox': 'hedge', 'WiredFence': 'wired',
        'StoneWiredFence': 'wired4', 'FenceGateBlock': 'gate', 'DoubleGate': 'double_gate', 'MetalFence': 'metal_fence',
        'MetalFenceMiddle': 'metal_fence_middle', 'PathBlock': 'path', 'FacingPathBlock': 'facing_path',
        'EngravedBlock': 'engraved', 'FlattenedBlock': 'flattened', 'SlabBlock': 'slab', 'StairBlock': 'stairs'}
TIP = {'MetalToolTip': 'mcwlegacy.metaldoor.desc', 'GarageToolTip': 'mcwlegacy.garage.desc',
       'StackableTooltip': 'mcwlegacy.stackable.desc', 'FuelItemBlockStackable': 'mcwlegacy.stackable.desc',
       'EngravedBlockTooltip': 'mcwlegacy.engraved.desc', 'FlattenedBlockTooltip': 'mcwlegacy.flattened.desc'}

blocks = []          # dicts: ns, name, kind, mat, tip, fuel
for ns in NS:
    s = (DEC / DECDIR[ns] / f'com/{ns}/kikoz/init/BlockInit.java').read_text()
    items = item_classes(ns)
    for m in re.finditer(r'"([a-z0-9_]+)",\s*\(\)\s*->\s*new ([A-Za-z.]+)\((.*?)\)\s*\)\s*;', s, re.S):
        name, cls, args = m.groups()
        st = re.search(r'BlockSetType\.(f_\w+)', args)
        mat = material(name, cls, st.group(1) if st else None)
        icls = items.get(name, 'BlockItem')
        fuel = 0
        if icls.startswith('FuelItemBlock'): fuel = 50 if ns == 'mcwpaths' else 300
        blocks.append(dict(ns=ns, name=name, kind=KIND[cls], mat=mat, tip=TIP.get(icls, ''), fuel=fuel))
names = [b['name'] for b in blocks]
assert len(names) == len(set(names)), 'block name clash'

# plain items (door/trapdoor "prints"): trapdoor prints clash with door prints -> trapdoor_print_*
ITEMS = []   # (ns, old_name, new_name)
for ns in ('mcwdoors', 'mcwtrpdoors'):
    for n, c in item_classes(ns).items():
        if c == 'ToolTip':
            ITEMS.append((ns, n, n if ns == 'mcwdoors' else 'trapdoor_' + n))
RENAME = {(ns, o): n for ns, o, n in ITEMS}


def out_id(ns, name): return 'mcwlegacy:' + RENAME.get((ns, name), name)


# ------------------------------------------------------------ textures (1.20 vanilla -> 1.12 + tint for 1.13+ blocks)
V = {  # 1.20 minecraft:block/<k> -> (1.12 blocks/<tex>, tint or None)
    'anvil': ('anvil_base', None), 'glass': ('glass', None), 'stone': ('stone', None), 'cobblestone': ('cobblestone', None),
    'mossy_cobblestone': ('cobblestone_mossy', None), 'terracotta': ('hardened_clay', None),
    'granite': ('stone_granite', None), 'diorite': ('stone_diorite', None), 'andesite': ('stone_andesite', None),
    'polished_granite': ('stone_granite_smooth', None), 'polished_diorite': ('stone_diorite_smooth', None),
    'polished_andesite': ('stone_andesite_smooth', None), 'sandstone': ('sandstone_normal', None),
    'sandstone_top': ('sandstone_top', None), 'red_sandstone': ('red_sandstone_normal', None),
    'red_sandstone_top': ('red_sandstone_top', None), 'prismarine': ('prismarine_rough', None),
    'prismarine_bricks': ('prismarine_bricks', None), 'dark_prismarine': ('prismarine_dark', None),
    'stone_bricks': ('stonebrick', None), 'nether_bricks': ('nether_brick', None), 'netherrack': ('netherrack', None),
    'end_stone_bricks': ('end_bricks', None), 'end_stone': ('end_stone', None), 'quartz_block_top': ('quartz_block_top', None),
    'quartz_bricks': ('quartz_block_side', None), 'packed_mud': ('dirt', 0xE8D0C0),
    'mud_bricks': ('brick', 0xE6C8B4),
    'deepslate': ('stone', 0x6E6E78), 'cobbled_deepslate': ('cobblestone', 0x66666E), 'deepslate_bricks': ('stonebrick', 0x60606A),
    'deepslate_tiles': ('stonebrick', 0x50505A), 'polished_deepslate': ('stone_andesite_smooth', 0x6A6A72),
    'blackstone': ('cobblestone', 0x46404A), 'polished_blackstone_bricks': ('stonebrick', 0x4C4652),
    'cherry_leaves': ('leaves_oak', 0xF2A8C8), 'azalea_leaves': ('leaves_oak', 0x6C8E3C),
    'flowering_azalea_leaves': ('leaves_oak', 0x7C8E50), 'bamboo_stalk': ('planks_birch', 0x9AC060), 'bamboo_large_leaves': ('leaves_oak', 0x70A030),
}
for w, t in [('oak', 'oak'), ('spruce', 'spruce'), ('birch', 'birch'), ('jungle', 'jungle'), ('acacia', 'acacia'), ('dark_oak', 'big_oak')]:
    V[w + '_log'] = ('log_' + t, None); V[w + '_log_top'] = ('log_' + t + '_top', None)
    V[w + '_planks'] = ('planks_' + t, None); V['stripped_' + w + '_log'] = ('planks_' + t, None)
for w, (log, plank, tl, tp) in {   # 1.13+ woods: nearest 1.12 wood, multiplied towards the real colour
    'cherry': ('big_oak', 'birch', 0xC890B8, 0xFFC8C8), 'mangrove': ('jungle', 'jungle', 0xD09088, 0xE89088),
    'crimson': ('oak', 'oak', 0xA05878, 0x9C5CB8), 'warped': ('oak', 'oak', 0x4C9C98, 0x48B0C0),
    'bamboo': ('birch', 'birch', 0xF0E070, 0xFFF080)}.items():
    stem = 'stem' if w in ('crimson', 'warped') else 'log'
    V[f'{w}_{stem}'] = ('log_' + log, tl); V[f'{w}_{stem}_top'] = ('log_' + log + '_top', tl)
    V[f'stripped_{w}_{stem}'] = ('planks_' + plank, tp); V[f'{w}_planks'] = ('planks_' + plank, tp)
V['bamboo_block'] = ('planks_birch', 0xC8E070); V['stripped_bamboo_block'] = ('planks_birch', 0xFFF080)
TINTS = []   # index -> rgb; tintindex = 100 + index


def tex(t):
    """1.20 texture id -> (1.12 texture id, tint index or None)."""
    if t.startswith('#'): return t, None
    ns, _, path = t.partition(':') if ':' in t else ('minecraft', None, t)
    if ns == 'minecraft':
        k = path.split('/', 1)[1]
        if k not in V: raise SystemExit('unmapped vanilla texture ' + t)
        nt, tint = V[k]
        ti = None
        if tint is not None:
            if tint not in TINTS: TINTS.append(tint)
            ti = 100 + TINTS.index(tint)
        return 'minecraft:blocks/' + nt, ti
    if ns in NS: return f'mcwlegacy:{NS[ns]}/{path}', None
    raise SystemExit('unmapped texture ' + t)


# ------------------------------------------------------------ models: flatten every chain into one self-contained model
DROP = {'render_type', 'credit', 'groups', 'texture_size', 'gui_light', 'loader', 'parent', 'name'}
MCP = {'cube_all': 'block/cube_all', 'stairs': 'block/stairs', 'slab': 'block/half_slab', 'slab_top': 'block/upper_slab',
       'outer_stairs': 'block/outer_stairs', 'inner_stairs': 'block/inner_stairs', 'carpet': 'block/carpet',
       'block': 'block/block', 'thin_block': 'block/thin_block', 'template_wall_side': 'block/wall_side', 'cube': 'block/cube'}


def load(ref):
    """model id (1.20 namespace) -> json"""
    ns, _, path = ref.partition(':') if ':' in ref else ('minecraft', None, ref)
    if ns == 'minecraft':
        k = path.split('/', 1)[1]
        p = MC / (MCP.get(k, 'block/' + k) + '.json')
        return rd(p), 'mc'
    return rd(X / f'assets/{ns}/models/{path}.json'), ns


def flatten(ref):
    chain, r = [], ref
    while r:
        if r in ('item/generated', 'minecraft:item/generated', 'builtin/generated'):
            chain.append(('GEN', {})); break
        d, src = load(r)
        chain.append((src, d))
        p = d.get('parent')
        r = ('minecraft:' + p if src == 'mc' and ':' not in p else p) if p else None
    textures, display, elements, ao = {}, {}, None, None
    gen = chain[-1][0] == 'GEN'
    for src, d in reversed(chain):
        for k, v in d.get('textures', {}).items():
            textures[k] = v if v.startswith('#') or src != 'mc' else v
        display.update(d.get('display', {}))
        if 'elements' in d: elements = d['elements']
        if 'ambientocclusion' in d: ao = d['ambientocclusion']
    # 1.12 vanilla template textures carry 1.12 ids already; 1.20 ones get converted
    def res(v, depth=0):
        while v.startswith('#') and depth < 20:
            v = textures.get(v[1:], v); depth += 1
        return v
    out = {}
    if gen:
        out['parent'] = 'item/generated'
        out['textures'] = {k: tex(res(v))[0] for k, v in textures.items() if not res(v).startswith('#')}
        if display: out['display'] = display
        return out
    tmap = {}
    for k, v in textures.items():
        rv = res(v)
        if rv.startswith('#'): continue
        tmap[k] = rv if rv.startswith('minecraft:blocks/') or rv.startswith('blocks/') else tex(rv)
    out['textures'] = {k: (v if isinstance(v, str) else v[0]) for k, v in tmap.items()}
    if ao is not None: out['ambientocclusion'] = ao
    if display: out['display'] = display
    els = []
    for e in elements or []:
        e = {k: v for k, v in e.items() if k not in DROP}
        faces = {}
        for fn, f in e.get('faces', {}).items():
            f = dict(f)
            key = f['texture'][1:] if f['texture'].startswith('#') else None
            v = tmap.get(key) if key else None
            if key is None:
                v = tex(f['texture']); f['texture'] = v[0]
            if isinstance(v, tuple) and v[1] is not None:   # Macaw registers no colour handlers: its tintindex 0 is inert
                f['tintindex'] = v[1]
            faces[fn] = f
        e['faces'] = faces
        els.append(e)
    out['elements'] = els
    if 'particle' not in out['textures'] and out['textures']:
        out['textures']['particle'] = next(iter(out['textures'].values()))
    return out


def model_out(ref):
    """1.20 model id -> 1.12 blockstate model id (writes the flattened model once)"""
    ns, _, path = ref.partition(':')
    if ns not in NS: raise SystemExit('foreign model ' + ref)
    rel = f'{NS[ns]}/{path.split("/", 1)[1]}'
    p = OUT / f'models/block/{rel}.json'
    if not p.exists(): wr(p, flatten(ref))
    return 'mcwlegacy:' + rel


# ------------------------------------------------------------ blockstates -> 1.12 multipart
DROP_PROPS = {'waterlogged': 'false'}
KEEP_POWERED = {'door', 'japanese', 'stable', 'garage', 'gate'}


def apply(a):
    if isinstance(a, list): return [x for x in (apply(y) for y in a) if x]
    if a['model'] == 'minecraft:block/air': return None
    a = dict(a); a['model'] = model_out(a['model']); return a


def blockstate(d, kind):
    drop = dict(DROP_PROPS)
    if kind not in KEEP_POWERED: drop['powered'] = 'false'
    parts = []
    if 'variants' in d:
        for key, val in d['variants'].items():
            w, ok = {}, True
            for x in filter(None, key.split(',')):
                n, v = x.split('=')
                if n in drop:
                    ok = ok and v == drop[n]; continue
                w[n] = v
            if not ok: continue
            a = apply(val)
            if not a: continue
            parts.append({'when': w, 'apply': a} if w else {'apply': a})
    else:
        def clean(w):
            if 'OR' in w:
                o = [x for x in (clean(y) for y in w['OR']) if x is not None]
                return {'OR': o} if o else None
            w = dict(w)
            for n in list(w):
                if n in drop:
                    if drop[n] not in str(w.pop(n)).split('|'): return None
            return w
        for c in d['multipart']:
            w = c.get('when')
            if w is not None:
                w = clean(w)
                if w is None: continue
            a = apply(c['apply'])
            if not a: continue
            parts.append({'when': w, 'apply': a} if w else {'apply': a})
    return {'multipart': parts}


if OUT.exists(): shutil.rmtree(OUT)
for b in blocks:
    d = rd(X / f'assets/{b["ns"]}/blockstates/{b["name"]}.json')
    wr(OUT / f'blockstates/{b["name"]}.json', blockstate(d, b['kind']))
    im = X / f'assets/{b["ns"]}/models/item/{b["name"]}.json'
    if im.exists():
        wr(OUT / f'models/item/{b["name"]}.json', flatten(f'{b["ns"]}:item/{b["name"]}'))
    else:   # no item model upstream: first blockstate model
        first = json.loads((OUT / f'blockstates/{b["name"]}.json').read_text())['multipart'][0]['apply']
        first = first[0] if isinstance(first, list) else first
        wr(OUT / f'models/item/{b["name"]}.json', {'parent': first['model'].replace('mcwlegacy:', 'mcwlegacy:block/')})
for ns, o, n in ITEMS:
    wr(OUT / f'models/item/{n}.json', flatten(f'{ns}:item/{o}'))

# textures: copy everything (sizes are small) under textures/<family>/
for ns, short in NS.items():
    src = X / f'assets/{ns}/textures'
    for f in src.rglob('*'):
        if f.is_file():
            dst = OUT / 'textures' / short / f.relative_to(src)
            dst.parent.mkdir(parents=True, exist_ok=True); shutil.copy(f, dst)
# sounds
snd = rd(X / 'assets/mcwdoors/sounds.json')
for k, v in snd.items():
    v['sounds'] = [s.replace('mcwdoors:', 'mcwlegacy:doors/') for s in v['sounds']]
    v['subtitle'] = v['subtitle'].replace('mcwdoors', 'mcwlegacy')
wr(OUT / 'sounds.json', snd)
shutil.copytree(X / 'assets/mcwdoors/sounds', OUT / 'sounds/doors')

# ------------------------------------------------------------ lang (.json -> 1.12 .lang)
langs = {}
for ns in NS:
    for f in (X / f'assets/{ns}/lang').glob('*.json'):
        txt = f.read_text(encoding='utf-8-sig')
        d = None
        for fix in (lambda t: t, lambda t: re.sub(r',\s*}', '}', t), lambda t: re.sub(r'"\s*\n(\s*)"', '",\n\\1"', re.sub(r',\s*}', '}', t))):
            try: d = json.loads(fix(txt)); break
            except Exception: pass
        if d is None: print('skip broken lang', ns, f.name); continue
        L = langs.setdefault(f.stem.lower(), {})
        for k, v in d.items():
            m = re.match(r'(block|item)\.(\w+)\.(\w+)$', k)
            if m:
                nm = RENAME.get((m.group(2), m.group(3)), m.group(3))
                L[f'tile.mcwlegacy.{nm}.name' if m.group(1) == 'block' else f'item.mcwlegacy.{nm}.name'] = v
                continue
            m = re.match(r'(mcw\w+)\.(\w+\.desc)$', k)
            if m: L['mcwlegacy.' + m.group(2).replace('crafting.desc', 'crafting.desc')] = v; continue
            if k.startswith('subtitle.'): L[k.replace('mcwdoors', 'mcwlegacy')] = v; continue
            if k.startswith('itemGroup.'): L['itemGroup.mcwlegacy.' + NS[ns]] = v
en = langs['en_us']
for ns, o, n in ITEMS:   # prints: block items get the plain-name lang key too
    pass
for b in blocks:   # 1.12 item blocks use tile.*.name already
    assert f'tile.mcwlegacy.{b["name"]}.name' in en, b['name']
for code, L in langs.items():
    (OUT / 'lang').mkdir(parents=True, exist_ok=True)
    (OUT / f'lang/{code}.lang').write_text('\n'.join(f'{k}={v}' for k, v in sorted(L.items())) + '\n', encoding='utf-8')

# ------------------------------------------------------------ ingredients: 1.20 id -> candidate 1.12 items (mod decides at load)
P = lambda *x: list(x)
ING = {
    'minecraft:stick': P('minecraft:stick'), 'minecraft:iron_bars': P('minecraft:iron_bars'),
    'minecraft:glass_pane': P('minecraft:glass_pane'), 'minecraft:glass': P('minecraft:glass'), 'minecraft:paper': P('minecraft:paper'),
    'minecraft:iron_ingot': P('minecraft:iron_ingot'), 'minecraft:iron_nugget': P('futuremc:iron_nugget', 'minecraft:iron_nugget'),
    'minecraft:string': P('minecraft:string'), 'minecraft:bone_meal': P('minecraft:dye@15'),
    'minecraft:black_dye': P('minecraft:dye@0'), 'minecraft:yellow_dye': P('minecraft:dye@11'),
    'minecraft:gray_dye': P('minecraft:dye@8'), 'minecraft:light_gray_dye': P('minecraft:dye@7'),
    'minecraft:barrel': P('futuremc:barrel', 'minecraft:chest'),
    'minecraft:bamboo': P('futuremc:bamboo', 'ubm:bamboo', 'minecraft:reeds'),
    'minecraft:granite': P('minecraft:stone@1'), 'minecraft:polished_granite': P('minecraft:stone@2'),
    'minecraft:diorite': P('minecraft:stone@3'), 'minecraft:polished_diorite': P('minecraft:stone@4'),
    'minecraft:andesite': P('minecraft:stone@5'), 'minecraft:polished_andesite': P('minecraft:stone@6'),
    'minecraft:sandstone': P('minecraft:sandstone@0'), 'minecraft:smooth_sandstone': P('minecraft:sandstone@2'),
    'minecraft:red_sandstone': P('minecraft:red_sandstone@0'), 'minecraft:smooth_red_sandstone': P('minecraft:red_sandstone@2'),
    'minecraft:stone_bricks': P('minecraft:stonebrick@0'), 'minecraft:mossy_stone_bricks': P('minecraft:stonebrick@1'),
    'minecraft:bricks': P('minecraft:brick_block'), 'minecraft:cobblestone': P('minecraft:cobblestone'),
    'minecraft:mossy_cobblestone': P('minecraft:mossy_cobblestone'), 'minecraft:quartz_block': P('minecraft:quartz_block@0'),
    'minecraft:quartz_bricks': P('futuremc:quartz_bricks', 'minecraft:quartz_block@1'),
    'minecraft:prismarine': P('minecraft:prismarine@0'), 'minecraft:prismarine_bricks': P('minecraft:prismarine@1'),
    'minecraft:dark_prismarine': P('minecraft:prismarine@2'), 'minecraft:nether_bricks': P('minecraft:nether_brick'),
    'minecraft:end_stone_bricks': P('minecraft:end_bricks'), 'minecraft:end_stone': P('minecraft:end_stone'),
    'minecraft:netherrack': P('minecraft:netherrack'), 'minecraft:dirt': P('minecraft:dirt@0'), 'minecraft:podzol': P('minecraft:dirt@2'),
    'minecraft:gravel': P('minecraft:gravel'), 'minecraft:sand': P('minecraft:sand@0'), 'minecraft:red_sand': P('minecraft:sand@1'),
    'minecraft:blackstone': P('futuremc:blackstone', 'nb:blackstone'),
    'minecraft:polished_blackstone': P('futuremc:polished_blackstone', 'nb:polished_blackstone'),
    'minecraft:polished_blackstone_bricks': P('futuremc:polished_blackstone_bricks', 'nb:polished_blackstone_bricks'),
    'minecraft:deepslate': P('deeperdepths:deepslate', 'depthsupdate:deepslate', 'retrofuturemc:deepslate', 'ubm:deepslate', 'stacked_dimensions_warden:deepslate'),
    'minecraft:cobbled_deepslate': P('deeperdepths:cobbled_deepslate', 'depthsupdate:cobbled_deepslate', 'retrofuturemc:cobbled_deepslate', 'stacked_dimensions_warden:cobbled_deepslate'),
    'minecraft:polished_deepslate': P('deeperdepths:polished_deepslate', 'depthsupdate:polished_deepslate', 'retrofuturemc:polished_deepslate'),
    'minecraft:deepslate_bricks': P('deeperdepths:deepslate_bricks', 'depthsupdate:deepslate_bricks', 'retrofuturemc:deepslate_bricks', 'ubm:deepslate_bricks'),
    'minecraft:deepslate_tiles': P('deeperdepths:deepslate_tiles', 'depthsupdate:deepslate_tiles', 'retrofuturemc:deepslate_tiles', 'ubm:deepslate_tiles'),
    'minecraft:mud_bricks': P('ubm:mud_bricks', 'lepidodendron:mud_bricks'), 'minecraft:packed_mud': P('ubm:packed_mud'),
    'minecraft:oak_door': P('minecraft:wooden_door'), 'minecraft:oak_trapdoor': P('minecraft:trapdoor'),
    'minecraft:oak_leaves': P('minecraft:leaves@0'), 'minecraft:spruce_leaves': P('minecraft:leaves@1'),
    'minecraft:birch_leaves': P('minecraft:leaves@2'), 'minecraft:jungle_leaves': P('minecraft:leaves@3'),
    'minecraft:acacia_leaves': P('minecraft:leaves2@0'), 'minecraft:dark_oak_leaves': P('minecraft:leaves2@1'),
    'minecraft:cherry_leaves': P('futuremc:cherry_leaves', 'ubm:cherry_leaves', 'biomesoplenty:leaves_3@9'),
    'minecraft:mangrove_leaves': P('ubm:mangrove_leaves', 'biomesoplenty:leaves_1@10'),
    'minecraft:azalea_leaves': P('ubm:azalea_leaves', 'deeperdepths:azalea_leaves'),
    'minecraft:flowering_azalea_leaves': P('ubm:flowering_azalea_leaves', 'deeperdepths:flowering_azalea_leaves'),
    'minecraft:stripped_bamboo_block': P('ubm:stripped_bamboo_block', 'ubm:bamboo_block', 'futuremc:bamboo'),
    'minecraft:bamboo_block': P('ubm:bamboo_block', 'futuremc:bamboo'),
}
V12 = {'oak': 0, 'spruce': 1, 'birch': 2, 'jungle': 3, 'acacia': 4, 'dark_oak': 5}
for w, i in V12.items():
    ING[f'minecraft:{w}_planks'] = P(f'minecraft:planks@{i}')
    ING[f'minecraft:{w}_log'] = P(f'minecraft:log@{i}' if i < 4 else f'minecraft:log2@{i - 4}')
    ING[f'minecraft:{w}_slab'] = P(f'minecraft:wooden_slab@{i}')
    if w != 'oak':
        ING[f'minecraft:{w}_door'] = P(f'minecraft:{w}_door')
        ING[f'minecraft:{w}_trapdoor'] = P(f'quark:{w}_trapdoor', f'futuremc:{w}_trapdoor', 'minecraft:trapdoor')
MOD_WOOD = {'cherry': ('ubm', 'biomesoplenty', 1), 'mangrove': ('ubm', 'biomesoplenty', 6)}
for w, (u, bop, i) in MOD_WOOD.items():
    ING[f'minecraft:{w}_planks'] = P(f'{u}:{w}_planks', f'futuremc:{w}_planks', f'{bop}:planks_0@{i}')
    ING[f'minecraft:{w}_log'] = P(f'{u}:{w}_log', f'futuremc:{w}_log', f'{bop}:log_{i // 4}@{i % 4}')
    ING[f'minecraft:{w}_slab'] = P(f'{u}:{w}_slab', f'futuremc:{w}_slab', f'{bop}:wood_slab_0@{i}')
    ING[f'minecraft:{w}_door'] = P(f'{u}:{w}_door', f'{bop}:{w}_door')
    ING[f'minecraft:{w}_trapdoor'] = P(f'{u}:{w}_trapdoor', 'minecraft:trapdoor')
for w in ('crimson', 'warped'):
    for k in ('planks', 'slab', 'door', 'trapdoor', 'stem'):
        ING[f'minecraft:{w}_{k}'] = P(f'futuremc:{w}_{k}', f'nb:{w}_{k}', f'ubm:{w}_{k}')
for k in ('planks', 'slab', 'door', 'trapdoor'):
    ING[f'minecraft:bamboo_{k}'] = P(f'ubm:bamboo_{k}', f'futuremc:bamboo_{k}')
TAGS = {'minecraft:logs': 'logWood', 'minecraft:wooden_fences': 'fenceWood', 'minecraft:planks': 'plankWood'}
USED = set()


def ing(x):
    if isinstance(x, list): return [ing(y) for y in x]
    if 'tag' in x:
        return {'type': 'forge:ore_dict', 'ore': TAGS[x['tag']]}
    i = x['item']
    ns = i.split(':')[0]
    if ns in NS:
        return {'item': out_id(ns, i.split(':')[1])}
    if i not in ING: raise SystemExit('unmapped ingredient ' + i)
    USED.add(i)
    return {'type': 'forge:ore_dict', 'ore': 'mcwl:' + i.split(':')[1]}


def result(r):
    if isinstance(r, str): r = {'item': r}
    ns, n = r['item'].split(':')
    o = {'item': out_id(ns, n)}
    if r.get('count', 1) != 1: o['count'] = r['count']
    return o


stonecut = []
RD = OUT / 'recipes'
for ns in NS:
    for f in sorted((X / f'data/{ns}/recipes').glob('*.json')):
        d = json.loads(f.read_text())
        t = d['type'].split(':')[1]
        if t == 'stonecutting':
            stonecut.append({'in': ing(d['ingredient']), 'out': result({'item': d['result'], 'count': d.get('count', 1)})})
            continue
        o = {'type': 'minecraft:' + ('crafting_shaped' if t == 'crafting_shaped' else 'crafting_shapeless')}
        if 'group' in d: o['group'] = 'mcwlegacy:' + d['group']
        if t == 'crafting_shaped':
            o['pattern'] = d['pattern']; o['key'] = {k: ing(v) for k, v in d['key'].items()}
        else:
            o['ingredients'] = [ing(v) for v in d['ingredients']]
        o['result'] = result(d['result'])
        wr(RD / f'{NS[ns]}_{f.stem}.json', o)
wr(OUT / 'stonecutting.json', stonecut)
wr(OUT / 'ingredients.json', {('mcwl:' + k.split(':')[1]): ING[k] for k in sorted(USED)})
wr(OUT / 'tints.json', TINTS)

# ------------------------------------------------------------ block table for the mod
with open(OUT / 'blocks.tsv', 'w') as f:
    for b in blocks:
        f.write('\t'.join([NS[b['ns']], b['name'], b['kind'], b['mat'], b['tip'] or '-', str(b['fuel'])]) + '\n')
    for ns, o, n in ITEMS:
        f.write('\t'.join([NS[ns], n, 'item', '-', 'mcwlegacy.crafting.desc', '0']) + '\n')
print(len(blocks), 'blocks,', len(ITEMS), 'items,', len(stonecut), 'stonecutting,', len(list(RD.glob('*.json'))), 'recipes,',
      len(TINTS), 'tints', len(USED), 'ingredient ids')
