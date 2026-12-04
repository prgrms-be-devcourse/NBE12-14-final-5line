"""Sample CPU and block I/O for the disposable benchmark DB while the JVM observer is running."""
import csv
from pathlib import Path
import subprocess
import sys
import time

run = Path(sys.argv[1])
with (run / 'mysql_resources.csv').open('w') as file:
    writer = csv.writer(file)
    writer.writerow(['epoch_ms','cpu_us','read_bytes','written_bytes','throttled_us'])
    while not (run / 'monitor.stop').exists():
        if (run / 'jvm.csv').exists():
            cmd = ['docker','exec','outpick-perf-7d7c809','sh','-c',
                   'cat /sys/fs/cgroup/cpu.stat /sys/fs/cgroup/io.stat']
            result = subprocess.run(cmd, capture_output=True, text=True, timeout=4)
            if result.returncode == 0:
                cpu = {}
                io = {'rbytes':0,'wbytes':0}
                for line in result.stdout.splitlines():
                    pairs = line.split()
                    if len(pairs)==2 and '=' not in line:
                        cpu[pairs[0]]=int(pairs[1])
                    else:
                        for pair in pairs[1:]:
                            key, value = pair.split('=')
                            if key in io: io[key]+=int(value)
                writer.writerow([round(time.time()*1000),cpu['usage_usec'],io['rbytes'],io['wbytes'],cpu['throttled_usec']])
                file.flush()
        time.sleep(.5)
