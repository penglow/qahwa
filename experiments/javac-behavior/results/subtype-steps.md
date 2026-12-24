| input | memo | answer | steps | depth | largest type (nodes) |
|---|---|---|---:|---:|---:|
| kp1 cycle | yes | no | 1 | 1 | 3 |
| kp1 cycle | no | no | 1 | 1 | 3 |
| kp2 expanding | yes | depth limit | 101 | 101 | 54 |
| kp2 expanding | no | depth limit | 101 | 101 | 54 |
| kp3 n=2 | yes | yes | 10 | 10 | 7 |
| kp3 n=2 | no | yes | 10 | 10 | 7 |
| kp3 n=4 | yes | yes | 34 | 34 | 9 |
| kp3 n=4 | no | yes | 34 | 34 | 9 |
| kp3 n=6 | yes | depth limit | 101 | 101 | 11 |
| kp3 n=6 | no | depth limit | 101 | 101 | 11 |
| kp3 n=8 | yes | depth limit | 101 | 101 | 13 |
| kp3 n=8 | no | depth limit | 101 | 101 | 13 |
| kp3 n=10 | yes | depth limit | 101 | 101 | 15 |
| kp3 n=10 | no | depth limit | 101 | 101 | 15 |
| kp3 n=12 | yes | depth limit | 101 | 101 | 17 |
| kp3 n=12 | no | depth limit | 101 | 101 | 17 |
| kp3 n=16 | yes | depth limit | 101 | 101 | 21 |
| kp3 n=16 | no | depth limit | 101 | 101 | 21 |
| nested 5 | yes | yes | 6 | 6 | 11 |
| nested 5 | no | yes | 6 | 6 | 11 |
| nested 50 | yes | yes | 51 | 51 | 101 |
| nested 50 | no | yes | 51 | 51 | 101 |

The same with depth 5,000, to see where the answer would have been:

kp3 n=4: yes, steps 34, depth 34, largest type 9
kp3 n=6: yes, steps 130, depth 130, largest type 11
kp3 n=8: yes, steps 514, depth 514, largest type 13
kp3 n=10: yes, steps 2050, depth 2050, largest type 15
