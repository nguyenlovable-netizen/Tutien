PAL = dict(k='#1b1b2a',h='#2e2e4d',H='#5a5a8a',s='#f6d0a8',S='#d9a577',w='#f4f1ea',W='#bfbccf',b='#5fb0e6',B='#2f6aa3',
 g='#ffd84a',G='#c9962a',r='#e0483e',R='#9c2a2a',y='#fff0b0',p='#b58ae8',P='#7c52b8',e='#6fd36f',E='#3c8f3c',
 o='#f08a3c',O='#b8561c',n='#9a7a58',N='#5a4030',c='#c8f4ff',x='#ffffff',m='#8a8a9c',M='#4e4e60',d='#3a2a22',l='#7fd0ff',L='#2a78c8',a='#9a9aaa',A='#5a5a6a')
def mir(halves): return [h + h[::-1] for h in halves]

# --- tu sĩ ngồi thiền (16x16)
HEAD_CLOSED = ["......kk",".....khh","....khhh","...khhhH","...khhss","...kskss","...ksssS","....kssS"]
SIT_A = mir(HEAD_CLOSED + [".....kww","....kwww","...kwwWw","..kwwwwg",".kWwwsss",".kbbBBBB",".kBBBBBk","..kkkkkk"])
SIT_B = mir(HEAD_CLOSED + [".....kww","....kwww","...kwwWw","..kwwwwg",".kWwsyyy",".kbbBBBB",".kBBBBBk","..kkkkkk"])
# --- tu sĩ đứng (16x20) mắt mở
HEAD_OPEN = ["......kk",".....khh","....khhh","...khhhH","...khhss","...kskss","...kskSS","....kssS"]
BODY = [".....kww","....kwww","...kwwww","...kwWww","...kwwwg","...kBBBg","...kBBBb"]
STAND_A = mir(HEAD_OPEN + BODY + ["....kBBB","....kBBk","....kbbk","....kddk","...kkddk"])
STAND_B = mir(HEAD_OPEN + BODY + ["....kBBB","....kBBB","....kbbk","....kddk","...kkddk"])

# --- Linh Lang (sói) 16x12, nhìn thẳng
WOLF_A = [
"..kk........kk..",
".kmmk......kmmk.",
".kmmmkkkkkkmmmk.",
".kmmmmmmmmmmmmk.",
"kmmrrmmmmmmrrmmk",
"kmmrkmmmmmmkrmmk",
"kmmmmmMMMMmmmmmk",
".kmmmMkMMkMmmmk.",
"..kmmMMMMMMmmk..",
"..kmMxMMMMxMmk..",
"...kmMxMMxMmk...",
"....kkkkkkkk....",
]
WOLF_B = [
"..kk........kk..",
".kmmk......kmmk.",
".kmmmkkkkkkmmmk.",
".kmmmmmmmmmmmmk.",
"kmmrrmmmmmmrrmmk",
"kmmrkmmmmmmkrmmk",
"kmmmmmMMMMmmmmmk",
".kmmmMkMMkMmmmk.",
"..kmMMMMMMMMmk..",
"..kMxMrrrrMxMk..",
"...kMxrrrrxMk...",
"....kkkkkkkk....",
]
# --- Hồ Ly 16x12
FOX_A = mir([".kk.....",".kook...",".koooooo","kooooooo","kooxkooo","kooooooo","kooooxxx",".kooxxxx","..kooxkk","...kooxx","....kkoo",".....kkk"])
FOX_B = mir([".kk.....",".kook...",".koooooo","kooooooo","kooxkooo","kooooooo","kooooxxx",".kooxxxx","..kooxkk","...koorr","....kkoo",".....kkk"])
# --- Quỷ Hỏa 16x14
GHOST_A = [
".......kk.......",
"......kbbk......",
".....kbbbbk.....",
"....kbbllbbk....",
"...kbbllllbbk...",
"..kbbllllllbbk..",
"..kblkkllkklbk..",
"..kblkkllkklbk..",
"..kbllllllllbk..",
"...kbblkklbbk...",
"...kbbllllbbk...",
"....kbbllbbk....",
"....kkbbbbkk....",
".....kkbbkk.....",
]
GHOST_B = list(GHOST_A); GHOST_B[0]="......kk........"; GHOST_B[1]=".....kbbk......."; GHOST_B[12]="....kkbbbkk....."[:16]; GHOST_B[13]="......kkkk......"

# --- BAT / SNAKE / SPIDER / GOLEM / SKULL / DRAGON (a,A = màu thân sáng/tối, đổi theo vùng)
BAT_A = mir(["kk......","kAk...kk","kAAk.kaa","kAaAkkaa","kAaaAkra",".kAaAkaa","..kAAkxa","...kkkka"])
BAT_B = mir(["........","......kk",".....kaa","kk..kkaa","kAkkAkra","kAAaAkaa",".kAAAkxa","..kkkkka"])
SNAKE_A = mir([".....kkk","....kaaa","...kaara","...kaaaa","....kaaa","....kaaa","..kkkaaA",".kaaaaAA","kaAaAaAA","kaaAaAaa",".kaaaaaa","..kkkkkk"])
SNAKE_B = mir([".....kkk","....kaaa","...kaara","...kaaaa","....kaar","....kaaa","..kkkaaA",".kaaaaAA","kaaAaAaA","kaAaAaAa",".kaaaaaa","..kkkkkk"])
SPIDER_A = mir(["..k.....",".k..kkkk","k..kaaaa","k.kaarra",".kkkaaaA","k.kaAAaa","k.kaAaAa",".kkaaAaA","k.kkAaaA","k..kkAAA",".k..kkkk","k......."])
SPIDER_B = mir(["k.......",".k..kkkk","k..kaaaa","k.kaarra",".kkkaaaA","k.kaAAaa","k.kaAaAa",".kkaaAaA","k.kkAaaA",".k.kkAAA","k..kkkkk","..k....."])
GOLEM_A = mir(["...kkkkk","..kaaaaa","..kayyAa","..kaaaaa","kkkkkkaa","kaaaaaaa","kaAaaaAa","kaAaakAa","kaaaaaAA","kkaaaaaa",".kaaakkk",".kaaak..",".kkkkk.."])
GOLEM_B = mir(["...kkkkk","..kaaaaa","..kaxxAa","..kaaaaa","kkkkkkaa","kaaaaaaa","kaAaaaAa","kaAaakAa","kaaaaaAA","kkaaaaaa",".kaaakkk",".kaaak..","kkkkkk.."])
SKULL_A = mir(["..kkkkkk",".kaaaaaa","kaaaaaaa","kaaaaaaa","kaakkkaa","kaakrkaa","kaakkkaa",".kaaaakk","..kaaaaa","..kaxkxk","..kaxxxA","...kkkkk"])
SKULL_B = mir(["..kkkkkk",".kaaaaaa","kaaaaaaa","kaaaaaaa","kaakkkaa","kaakykaa","kaakkkaa",".kaaaakk","..kaaaaa","..kakxkx","..kAAAAA","...kkkkk"])
DRAGON_A = mir(["kg......","kgk..kkk",".kgkkaaa",".kaaaaaa","kaaayyaa","kaaaaaAA",".kAaaaaa","..kaaakk","..kaaaaA","..kaxkxk","kk.kaaaa","ggk.kkkk",".gg.kaaA","....kkkk"])
DRAGON_B = mir(["kg......","kgk..kkk",".kgkkaaa",".kaaaaaa","kaaayyaa","kaaaaaAA",".kAaaaaa","..kaaakk","..kaaaaA","..kaxoxk",".kk.kaaa","gg.kkkkk",".g.kaaaA","....kkkk"])

SPRITES = dict(SIT_A=SIT_A,SIT_B=SIT_B,STAND_A=STAND_A,STAND_B=STAND_B,WOLF_A=WOLF_A,WOLF_B=WOLF_B,FOX_A=FOX_A,FOX_B=FOX_B,GHOST_A=GHOST_A,GHOST_B=GHOST_B,
 BAT_A=BAT_A,BAT_B=BAT_B,SNAKE_A=SNAKE_A,SNAKE_B=SNAKE_B,SPIDER_A=SPIDER_A,SPIDER_B=SPIDER_B,GOLEM_A=GOLEM_A,GOLEM_B=GOLEM_B,SKULL_A=SKULL_A,SKULL_B=SKULL_B,DRAGON_A=DRAGON_A,DRAGON_B=DRAGON_B)
