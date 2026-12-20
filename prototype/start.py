from pathlib import Path
import os, subprocess as sp, signal, time, json, sys, secrets, socket, urllib.request
from contextlib import contextmanager, ExitStack
from uuid import uuid4
work=Path('.prototype-local').resolve()
def docker(*args,**kwargs):
    return sp.check_output(['docker',*args],text=True,**kwargs).strip()
@contextmanager
def database(test):
    name='bank-demo-'+uuid4().hex[:12]
    args=[]
    if test: password=secrets.token_hex(24)
    else:
        cfg=work/'demo.json'
        if not cfg.exists():
            with cfg.open('x') as f: json.dump(dict(password=secrets.token_hex(24),volume=name),f)
        conf=json.loads(cfg.read_text())
        password=conf['password']
        args=['-v',conf['volume']+':/var/lib/postgresql/data']
    docker('run','--rm','-d','--name',name,'-p','127.0.0.1::5432','-e','POSTGRES_PASSWORD',
           '-e','POSTGRES_DB=bankdemo','-e','POSTGRES_USER=bankdemo',*args,'postgres:16-alpine',
           env=dict(os.environ,POSTGRES_PASSWORD=password))
    try:
        for _ in range(90):
            if sp.call(['docker','exec',name,'pg_isready','-h','127.0.0.1','-U','bankdemo','-d','bankdemo'],stdout=sp.DEVNULL)==0: break
            time.sleep(1)
        else: raise RuntimeError('Postgres did not start')
        port=docker('port',name,'5432/tcp').split(':')[-1]
        yield dict(BANK_DB_URL=f'jdbc:postgresql://127.0.0.1:{port}/bankdemo',BANK_DB_USER='bankdemo',BANK_DB_PASSWORD=password)
    finally: docker('stop',name)
@contextmanager
def server(args,folder,log,url,extra):
    with (work/log).open('a') as out:
        p=sp.Popen(args,cwd=folder,env=dict(os.environ,**extra),stdout=out,stderr=sp.STDOUT,start_new_session=True)
        try:
            for _ in range(180):
                if p.poll() is not None: raise RuntimeError(f'Start failed. See {out.name}')
                try:
                    with urllib.request.urlopen(url,timeout=2) as r:
                        if r.status==200: break
                except OSError: pass
                time.sleep(1)
            else: raise RuntimeError(f'Timeout. See {out.name}')
            yield
        finally:
            if p.poll() is None:
                os.killpg(p.pid,signal.SIGTERM)
                try: p.wait(15)
                except sp.TimeoutExpired:
                    os.killpg(p.pid,signal.SIGKILL)
                    p.wait()
def main():
    test=sys.argv[1]=='test'
    front=Path(sys.argv[2]).resolve()
    for port in [4200,8080]:
        with socket.socket() as sock:
            sock.setsockopt(socket.SOL_SOCKET,socket.SO_REUSEADDR,1)
            sock.bind(('127.0.0.1',port))
    jar,=Path('target').glob('*.jar')
    proxy=work/'proxy.json'
    proxy.write_text(json.dumps({'/api/**':{'target':'http://127.0.0.1:8080','changeOrigin':False}}))
    with database(test) as db, ExitStack() as stack:
        def api():
            return server(['java','-jar',str(jar),'--spring.profiles.active=postgres','--server.address=127.0.0.1','--server.port=8080'],'.','api.log','http://127.0.0.1:8080/api/auth/csrf',db)
        with api():
            stack.enter_context(server(['npm','start','--','--host','127.0.0.1','--port','4200','--proxy-config',str(proxy)],front,'angular.log','http://127.0.0.1:4200/',{'NG_CLI_ANALYTICS':'false','CI':'true'}))
            if not test:
                print('Open port 4200 privately. Press Ctrl+C to stop.',flush=True)
                while True: time.sleep(60)
            from smoke import exercise
            password=secrets.token_hex(16)
            exercise(password,False,work)
        print('Restarting Spring Boot against the same PostgreSQL database',flush=True)
        with api(): exercise(password,True,work)
        print('PASS: balance and history survived restart. Screenshots in .prototype-local/')
if __name__=='__main__':
    try: main()
    except KeyboardInterrupt: pass
