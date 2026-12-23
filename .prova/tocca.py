import re,subprocess,sys,time
def sh(*a): return subprocess.run(["adb",*a],capture_output=True,text=True).stdout
sh("shell","uiautomator","dump","/sdcard/u.xml"); x=sh("shell","cat","/sdcard/u.xml")
for n in re.findall(r"<node [^>]*>",x):
    if f'content-desc="{sys.argv[1]}"' in n or f'text="{sys.argv[1]}"' in n:
        a=list(map(int,re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n).groups()))
        sh("shell","input","tap",str((a[0]+a[2])//2),str((a[1]+a[3])//2)); time.sleep(3); sys.exit()
print("non trovato",sys.argv[1])
