import json, sys
from pathlib import Path
root=Path(sys.argv[1])
mod="subdivisionmining"
materials={
 "stone":("stone","cobblestone","pickaxe",None),
 "cobblestone":("cobblestone","cobblestone","pickaxe",None),
 "dirt":("dirt","dirt","shovel",None),
 "deepslate":("deepslate","cobbled_deepslate","pickaxe",None),
 "iron_ore":("iron_ore","raw_iron","pickaxe","needs_stone_tool"),
 "coal_ore":("coal_ore","coal","pickaxe",None),
 "diamond_ore":("diamond_ore","diamond","pickaxe","needs_iron_tool")
}
def write(path,data):
    file=root/path
    file.parent.mkdir(parents=True,exist_ok=True)
    file.write_text(json.dumps(data,separators=(",",":")),encoding="utf-8")
lang={"key.subdivisionmining.mode":"Cycle mining mode","key.categories.subdivisionmining":"Subdivision Mining",
      "mode.subdivisionmining.0":"Mining: Standard","mode.subdivisionmining.1":"Mining: Precision","mode.subdivisionmining.2":"Mining: Smart"}
tags={}
dirs={"west":(-1,0,0),"east":(1,0,0),"down":(0,-1,0),"up":(0,1,0),"north":(0,0,-1),"south":(0,0,1)}
for name,(texture,result,tool,tier) in materials.items():
    block=name+"_tiles"
    fragment=name+"_fragment"
    lang["item."+mod+"."+fragment]=name.replace("_"," ").title()+" Fragment"
    lang["block."+mod+"."+block]=name.replace("_"," ").title()+" Tiles"
    tags.setdefault("mineable/"+tool,[]).append(mod+":"+block)
    if tier: tags.setdefault(tier,[]).append(mod+":"+block)
    variants={}
    for mask in range(1,255):
        elements=[]
        for i in range(8):
            if not mask & (1<<i): continue
            x,y,z=i&1,(i>>1)&1,(i>>2)&1
            faces={}
            for face,(dx,dy,dz) in dirs.items():
                a,b,c=x+dx,y+dy,z+dz
                inside=all(0<=q<2 for q in (a,b,c))
                if inside and mask & (1<<(a+2*b+4*c)): continue
                faces[face]={"texture":"#all"}
                if not inside: faces[face]["cullface"]=face
            if faces: elements.append({"from":[x*8,y*8,z*8],"to":[x*8+8,y*8+8,z*8+8],"faces":faces})
        model=block+"/"+str(mask)
        write("assets/"+mod+"/models/block/"+model+".json",{"parent":"minecraft:block/block","textures":{"all":"minecraft:block/"+texture,"particle":"minecraft:block/"+texture},"elements":elements})
        variants["mask="+str(mask)]={"model":mod+":block/"+model}
    write("assets/"+mod+"/blockstates/"+block+".json",{"variants":variants})
    # A miniature 3D cube, not a flat block texture. Half the normal GUI linear
    # size (roughly one quarter the area), so stack counts stay legible.
    write("assets/"+mod+"/models/item/"+fragment+".json",{
        "parent":"minecraft:block/cube_all","textures":{"all":"minecraft:block/"+texture},
        "display":{"gui":{"rotation":[30,225,0],"translation":[0,0,0],"scale":[0.3125]*3},
                   "ground":{"translation":[0,2,0],"scale":[0.125]*3},
                   "fixed":{"scale":[0.25]*3},
                   "firstperson_righthand":{"rotation":[0,45,0],"scale":[0.2]*3},
                   "firstperson_lefthand":{"rotation":[0,225,0],"scale":[0.2]*3},
                   "thirdperson_righthand":{"rotation":[75,45,0],"translation":[0,2.5,0],"scale":[0.1875]*3},
                   "thirdperson_lefthand":{"rotation":[75,45,0],"translation":[0,2.5,0],"scale":[0.1875]*3}}})
    write("data/"+mod+"/recipe/"+fragment+"_combine.json",{"type":"minecraft:crafting_shapeless","ingredients":[{"item":mod+":"+fragment} for _ in range(8)],"result":{"id":"minecraft:"+result,"count":1}})
for name,values in tags.items():
    write("data/minecraft/tags/block/"+name+".json",{"replace":False,"values":values})
write("assets/"+mod+"/lang/en_us.json",lang)
