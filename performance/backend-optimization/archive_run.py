"""Copy only numeric and public-fixture evidence from an explicitly selected run."""
import argparse
from pathlib import Path
from shutil import copyfile

parser = argparse.ArgumentParser()
parser.add_argument("directory", type=Path, help="the run= path printed by run.sh")
parser.add_argument("version", choices=("before", "after"))
parser.add_argument("mode", choices=("matrix", "isolated", "pool", "indexes", "driver"))
parser.add_argument("--output", type=Path, required=True, help="a new sample root (existing runs are preserved)")
args = parser.parse_args()
source = args.directory.resolve()
if not source.is_dir() or not source.name.startswith("outpick-opt-" + args.version + "."):
    parser.error("unexpected benchmark run directory")
destination = args.output / args.version / args.mode
destination.mkdir(parents=True, exist_ok=False)
files = [source / name for name in ("jvm.csv", "pool.csv", "driver.csv", "mysql_resources.csv")]
for size in ("692", "1000", "10000", "50000"):
    bucket = source / size
    files.extend(bucket.glob("*.csv"))
    files.extend(bucket.glob("*.json"))
    files.extend(bucket.glob("*/public_sql_plans.json"))
for item in files:
    if item.is_file():
        target = destination / item.relative_to(source)
        target.parent.mkdir(parents=True, exist_ok=True)
        copyfile(item, target)
