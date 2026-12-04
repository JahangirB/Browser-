#!/usr/bin/env bash
# Regenerates count_0_to_1_billion.txt (0..1,000,000,000, one per line, ~9.3 GB).
seq 0 1000000000 > count_0_to_1_billion.txt
