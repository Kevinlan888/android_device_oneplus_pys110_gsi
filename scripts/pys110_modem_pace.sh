#!/system/bin/sh

# Pace ccci_mdinit/ccci_fsd during MD1 bootup (~3s window) so NVRAM reads do not
# outrun modem MRS/USIME capability DB initialization on fast/lightweight AOSP boots
# (prevents FDD_usime_set_classmark2_and_3 NULL memcpy -> MPU_NOT_ALLOW).

PID=$(pidof ccci_mdinit)
if [ -z "$PID" ]; then
    exit 0
fi

cleanup() {
    kill -CONT "$PID" 2>/dev/null
    taskset -ap ff "$PID" >/dev/null 2>&1
    for tid in /proc/"$PID"/task/*; do
        t=${tid##*/}
        ionice -c 2 -n 4 -p "$t" >/dev/null 2>&1
    done
}
trap cleanup EXIT INT TERM

# Drop page cache so warm-cache retries don't serve NVRAM in <850us
echo 3 > /proc/sys/vm/drop_caches 2>/dev/null

# Lower ccci_mdinit from priority -20 / ioprio rt 4 during the bootup window
taskset -ap 01 "$PID" >/dev/null 2>&1
for tid in /proc/"$PID"/task/*; do
    t=${tid##*/}
    renice -n 39 -p "$t" >/dev/null 2>&1
    ionice -c 3 -p "$t" >/dev/null 2>&1
done

# Apply ~50% duty-cycle pacing for ~3.1s covering md_state 2->3->4 and MRS NVRAM reads
i=0
while [ "$i" -lt 90 ]; do
    kill -STOP "$PID" 2>/dev/null || break
    sleep 0.018
    kill -CONT "$PID" 2>/dev/null || break
    sleep 0.017
    i=$((i + 1))
    if [ $((i % 15)) -eq 0 ]; then
        st=$(getprop vendor.mtk.md1.status)
        if [ "$st" = "stop" ] || [ "$st" = "exception" ]; then
            break
        fi
    fi
done
