"""Neutral Android TV emulator only. No account, login or downloaded app contents."""
import os,subprocess,time
APP="com.aurora.store.tv.debug"
def adb(*args,check=True,timeout=35):
    return subprocess.run(["adb",*args],check=check,capture_output=True,text=True,timeout=timeout)
def pid():
    return adb("shell","pidof",APP,check=False).stdout.strip()
def provider_wake(expected):
    adb("shell","am","force-stop",APP)
    time.sleep(.5)
    assert not pid(),"force-stop failed"
    result=adb("shell","content","call","--uri","content://"+APP+".shizuku","--method","getBinder",check=False)
    time.sleep(1)
    woke=bool(pid())
    print("PROVIDER_WAKE",expected,woke,(result.stdout+result.stderr)[:220].replace("\\n"," "),flush=True)
    assert woke==expected,("provider wake mismatch",expected,woke)
def instrument(test):
    runners=adb("shell","pm","list","instrumentation").stdout.splitlines()
    line=next(x for x in runners if "target="+APP+")" in x)
    runner=line.split(" ")[0].split("instrumentation:")[1]
    r=adb("shell","am","instrument","-w","-r","-e","class",test,runner,check=False,timeout=180)
    print(r.stdout,r.stderr,flush=True)
    assert r.returncode==0 and "OK (" in r.stdout and "FAILURES!!!" not in r.stdout,("instrumentation failed",test)
provider_wake(False)
instrument("com.aurora.store.tv.ui.ShizukuSwitchTest")
provider_wake(False)
instrument("com.aurora.store.tv.ShizukuProviderStateTest#enableForExternalWake")
provider_wake(True)
instrument("com.aurora.store.tv.ShizukuProviderStateTest#disableForExternalWake")
provider_wake(False)
instrument("com.aurora.store.tv.ui.TvLoginWebViewFocusTest")
print("AURORA_TV_TARGETED_TESTS_PASS",flush=True)
