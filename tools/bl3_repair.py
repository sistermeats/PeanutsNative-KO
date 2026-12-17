"""Translate records from the app's private cache with its own offline tools."""
import os, sys, shutil
from pathlib import Path
import re

def repair(home, root, title):
    if not re.fullmatch("[0-9A-F]{16}",title): raise ValueError("invalid title")
    repo=home/'repo'
    os.environ.update(DM_GAME=title, DM_SPLIT_SELECTED='0', PN_REUSE='0',
        J='2', DMSH_VK_PROCS='1', DMSH_VK_REQUIRE_ALL='0', DMSH_VK_ZSTD_LEVEL='3',
        DMSH_VK_XLATE_J='1', DMSH_VK_BATCH='32', PYTHONDONTWRITEBYTECODE='1')
    sys.dont_write_bytecode=True
    sys.path[:0]=[str(repo/d) for d in ['dm/peanuts/mods','dm/games','dm/gfx/tools','dm/tools','dm/peanuts/reuse']]
    if os.name=='nt':
        import vk_android_win
        vk_android_win.install()
    import mod_shaders as mod, game, shader_split as S
    raw=root/'raw'
    cur=root/'extra.lib'
    old=mod.library_keys(str(cur))
    g=game.load()
    if g.id.upper()!=title: raise RuntimeError('wrong profile')
    work=root/'work'
    if work.exists(): shutil.rmtree(work)
    work.mkdir()
    try:
        records=S.nvn_dumps(str(raw))
        if not records: raise ValueError('no hash-matched shader records')
        tables=S.split_tables([],[],[],records,1,None,{},None)
        split=work/'split'
        split.mkdir()
        S.write_outputs(tables,str(split/'pkg'),*(str(split/n) for n in mod.TABLES))
        keys=set(mod.map_keys(split/'shader_map.tsv'))
        print('Shader recovery: validated',len(keys),'records, previous',len(old),flush=True)
        if not keys or not old.issubset(keys): raise ValueError('incomplete input')
        if keys==old: return
        prof=mod.profile_copy(g.dir,split,work/'profile'/g.id)
        # shader_split reads DM_GAME at import. Reload the tool modules for the auxiliary profile.
        for name in ('game','dmsh_chain','dmsh_facts','shader_split','vk_android_delta'):
            sys.modules.pop(name,None)
        out=work/'out'
        ret=mod.run_build(['--target','vulkan',str(split/'pkg'),str(out)]+sorted(keys),
            {'DM_GAME':str(prof),'DMSH_VK_RESULTS':str(root/'results'),'DMSH_VK_DELTA_FROM':'','DMSH_VK_ABSENT_FILE':''})
        if ret: raise RuntimeError('build exit %s'%ret)
        new=out/('v-'+mod.chain_version())/mod.LIB
        built=mod.library_keys(str(new))
        if not (old < built <= keys): raise RuntimeError('no safe improvement')
        os.replace(new,cur)
        print('Shader recovery ready:',len(built),'shaders;',len(keys-built),'not compiled',flush=True)
    finally:
        shutil.rmtree(work,ignore_errors=True)

if __name__=='__main__':
    home, root = (Path(x).resolve() for x in sys.argv[1:3])
    with (root/'worker.lock').open('ab') as lock:
        if os.name == 'posix':
            import fcntl
            fcntl.flock(lock.fileno(), fcntl.LOCK_EX)
        repair(home, root, sys.argv[3])
