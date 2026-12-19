from pathlib import Path
import subprocess as sp,sys,tempfile,struct
tools=Path(sys.argv[1])
root=Path(__file__).resolve().parent
sh=root/'motion/shaders'
data=['// Generated from qoqoqi/android-frame-interpolation 0.16 (GPL-3.0), see fi016/compile_ko.py']
with tempfile.TemporaryDirectory() as td:
 for name in 'luma half pack search4p median cut synth keep'.split():
    code=(sh/'common.glsl').read_text('utf8')
    base=name
    if name=='search4p':
        base='search'
        code=code.replace('#version 450','#version 450\n#define PACKED\n#define FIXED_N 4')
    src=Path(td)/(name+'.comp')
    src.write_text(code+'\n#line 1 1\n'+(sh/(base+'.comp')).read_text('utf8'),encoding='utf8')
    out=src.with_suffix('.spv')
    sp.check_call([tools/'glslc.exe','--target-env=vulkan1.1','-O','-o',out,src])
    sp.check_call([tools/'spirv-val.exe','--target-env','vulkan1.1',out])
    b=out.read_bytes()
    print(name,len(b))
    data.append('static const uint32_t fi_'+name+'[]={')
    for i in range(0,len(b),48):
        data.append(''.join('0x%08x,'%v for v in struct.iter_unpack('<I',b[i:i+48])))
    data.append('};')
(root.parent/'dm/gfx/vk_android/lsfg/fi_spv.h').write_bytes(('\n'.join(data)+'\n').encode())
