import java.util.*;

// Calls of the lists, `Arrays`, `Collections`, `Objects` and comparators that fail.
@SuppressWarnings({"unchecked", "rawtypes"})
public class ListFailures {
    static class Bad implements Comparable<Bad> { public int compareTo(Bad o) { return Z.boom(); } public boolean equals(Object o) { return Z.boom(); } public int hashCode() { return Z.boom(); } public String toString() { return Z.boom(); } }
    static class BadC implements Comparator<Object> { public int compare(Object a, Object b) { return Z.boom(); } }
    static class BadL<E> extends AbstractList<E> { int k; BadL(int k) { this.k = k; } public E get(int i) { return Z.boom(); } public int size() { if (k < 0) Z.boom(); return k; } }
    static class BadI<E> extends AbstractCollection<E> { int k; BadI(int k) { this.k = k; } public int size() { return 2; } public Iterator<E> iterator() { if (k == 0) Z.boom(); return new Iterator<E>() { public boolean hasNext() { if (k == 1) Z.boom(); return true; } public E next() { if (k == 2) Z.boom(); return null; } public void remove() { Z.boom(); } }; } }
    static <E> List<E> al(E... e) { return new ArrayList<>(Arrays.asList(e)); }
    static <E> List<E> ll(E... e) { return new LinkedList<>(Arrays.asList(e)); }
    static class My<E> extends ArrayList<E> { My(Collection<E> c) { super(c); } void rr(int a, int b) { removeRange(a, b); } }
    static class MyL<E> extends AbstractList<E> { public E get(int i) { return null; } public int size() { return 3; } void rr(int a, int b) { removeRange(a, b); } }
    static class Z { static <T> T boom() { int z = 0; z /= z; return null; } }
    static List<Object> m(boolean L) { return L ? ll(1, 2, 3) : al(1, 2, 3); } static List<Object> u(boolean L) { return m(L).subList(1, 3); } static final Bad b = new Bad();
    static class L { static <T> List<T> w(List<?> l) { return (List<T>) l; } }
    static class Cx implements Comparator<Integer> { public int compare(Integer a, Integer b) { return Integer.compare(a, b); } }
    static class SC extends AbstractCollection<Object> implements SequencedCollection<Object> { int k; SC(int k) { this.k = k; } public int size() { return 0; } public SequencedCollection<Object> reversed() { return this; } public Iterator<Object> iterator() { if (k == 0) Z.boom(); return new Iterator<Object>() { public boolean hasNext() { return true; } public Object next() { if (k == 1) Z.boom(); return 1; } public void remove() { if (k == 2) Z.boom(); } }; } }
    static class AL<E> extends AbstractList<E> { ArrayList<E> in = new ArrayList<>(); public int size() { return in.size(); } public E get(int i) { return in.get(i); } }
    static class AA<E> extends AbstractList<E> { Object[] a = {}; public int size() { return 0; } public E get(int i) { return (E) a[i]; } }
    static class AS<E> extends AbstractSequentialList<E> { LinkedList<E> in = new LinkedList<>(); public int size() { return in.size(); } public ListIterator<E> listIterator(int i) { return in.listIterator(i); } }

    public static void main(String[] a) {
        int i = Integer.parseInt(a[0]);
        switch (i / 100) {
            case 0 -> part0(i);
            case 1 -> part1(i);
            case 2 -> part2(i);
            case 3 -> part3(i);
            case 4 -> part4(i);
            case 5 -> part5(i);
            default -> { }
        }
    }
    static void part0(int i) {
        switch (i) {
            case 0 -> c0(); case 1 -> c1(); case 2 -> c2(); case 3 -> c3(); case 4 -> c4(); case 5 -> c5(); case 6 -> c6(); case 7 -> c7(); case 8 -> c8(); case 9 -> c9();
            case 10 -> c10(); case 11 -> c11(); case 12 -> c12(); case 13 -> c13(); case 14 -> c14(); case 15 -> c15(); case 16 -> c16(); case 17 -> c17(); case 18 -> c18(); case 19 -> c19();
            case 20 -> c20(); case 21 -> c21(); case 22 -> c22(); case 23 -> c23(); case 24 -> c24(); case 25 -> c25(); case 26 -> c26(); case 27 -> c27(); case 28 -> c28(); case 29 -> c29();
            case 30 -> c30(); case 31 -> c31(); case 32 -> c32(); case 33 -> c33(); case 34 -> c34(); case 35 -> c35(); case 36 -> c36(); case 37 -> c37(); case 38 -> c38(); case 39 -> c39();
            case 40 -> c40(); case 41 -> c41(); case 42 -> c42(); case 43 -> c43(); case 44 -> c44(); case 45 -> c45(); case 46 -> c46(); case 47 -> c47(); case 48 -> c48(); case 49 -> c49();
            case 50 -> c50(); case 51 -> c51(); case 52 -> c52(); case 53 -> c53(); case 54 -> c54(); case 55 -> c55(); case 56 -> c56(); case 57 -> c57(); case 58 -> c58(); case 59 -> c59();
            case 60 -> c60(); case 61 -> c61(); case 62 -> c62(); case 63 -> c63(); case 64 -> c64(); case 65 -> c65(); case 66 -> c66(); case 67 -> c67(); case 68 -> c68(); case 69 -> c69();
            case 70 -> c70(); case 71 -> c71(); case 72 -> c72(); case 73 -> c73(); case 74 -> c74(); case 75 -> c75(); case 76 -> c76(); case 77 -> c77(); case 78 -> c78(); case 79 -> c79();
            case 80 -> c80(); case 81 -> c81(); case 82 -> c82(); case 83 -> c83(); case 84 -> c84(); case 85 -> c85(); case 86 -> c86(); case 87 -> c87(); case 88 -> c88(); case 89 -> c89();
            case 90 -> c90(); case 91 -> c91(); case 92 -> c92(); case 93 -> c93(); case 94 -> c94(); case 95 -> c95(); case 96 -> c96(); case 97 -> c97(); case 98 -> c98(); case 99 -> c99();
            default -> { }
        }
    }
    static void part1(int i) {
        switch (i) {
            case 100 -> c100(); case 101 -> c101(); case 102 -> c102(); case 103 -> c103(); case 104 -> c104(); case 105 -> c105(); case 106 -> c106(); case 107 -> c107(); case 108 -> c108(); case 109 -> c109();
            case 110 -> c110(); case 111 -> c111(); case 112 -> c112(); case 113 -> c113(); case 114 -> c114(); case 115 -> c115(); case 116 -> c116(); case 117 -> c117(); case 118 -> c118(); case 119 -> c119();
            case 120 -> c120(); case 121 -> c121(); case 122 -> c122(); case 123 -> c123(); case 124 -> c124(); case 125 -> c125(); case 126 -> c126(); case 127 -> c127(); case 128 -> c128(); case 129 -> c129();
            case 130 -> c130(); case 131 -> c131(); case 132 -> c132(); case 133 -> c133(); case 134 -> c134(); case 135 -> c135(); case 136 -> c136(); case 137 -> c137(); case 138 -> c138(); case 139 -> c139();
            case 140 -> c140(); case 141 -> c141(); case 142 -> c142(); case 143 -> c143(); case 144 -> c144(); case 145 -> c145(); case 146 -> c146(); case 147 -> c147(); case 148 -> c148(); case 149 -> c149();
            case 150 -> c150(); case 151 -> c151(); case 152 -> c152(); case 153 -> c153(); case 154 -> c154(); case 155 -> c155(); case 156 -> c156(); case 157 -> c157(); case 158 -> c158(); case 159 -> c159();
            case 160 -> c160(); case 161 -> c161(); case 162 -> c162(); case 163 -> c163(); case 164 -> c164(); case 165 -> c165(); case 166 -> c166(); case 167 -> c167(); case 168 -> c168(); case 169 -> c169();
            case 170 -> c170(); case 171 -> c171(); case 172 -> c172(); case 173 -> c173(); case 174 -> c174(); case 175 -> c175(); case 176 -> c176(); case 177 -> c177(); case 178 -> c178(); case 179 -> c179();
            case 180 -> c180(); case 181 -> c181(); case 182 -> c182(); case 183 -> c183(); case 184 -> c184(); case 185 -> c185(); case 186 -> c186(); case 187 -> c187(); case 188 -> c188(); case 189 -> c189();
            case 190 -> c190(); case 191 -> c191(); case 192 -> c192(); case 193 -> c193(); case 194 -> c194(); case 195 -> c195(); case 196 -> c196(); case 197 -> c197(); case 198 -> c198(); case 199 -> c199();
            default -> { }
        }
    }
    static void part2(int i) {
        switch (i) {
            case 200 -> c200(); case 201 -> c201(); case 202 -> c202(); case 203 -> c203(); case 204 -> c204(); case 205 -> c205(); case 206 -> c206(); case 207 -> c207(); case 208 -> c208(); case 209 -> c209();
            case 210 -> c210(); case 211 -> c211(); case 212 -> c212(); case 213 -> c213(); case 214 -> c214(); case 215 -> c215(); case 216 -> c216(); case 217 -> c217(); case 218 -> c218(); case 219 -> c219();
            case 220 -> c220(); case 221 -> c221(); case 222 -> c222(); case 223 -> c223(); case 224 -> c224(); case 225 -> c225(); case 226 -> c226(); case 227 -> c227(); case 228 -> c228(); case 229 -> c229();
            case 230 -> c230(); case 231 -> c231(); case 232 -> c232(); case 233 -> c233(); case 234 -> c234(); case 235 -> c235(); case 236 -> c236(); case 237 -> c237(); case 238 -> c238(); case 239 -> c239();
            case 240 -> c240(); case 241 -> c241(); case 242 -> c242(); case 243 -> c243(); case 244 -> c244(); case 245 -> c245(); case 246 -> c246(); case 247 -> c247(); case 248 -> c248(); case 249 -> c249();
            case 250 -> c250(); case 251 -> c251(); case 252 -> c252(); case 253 -> c253(); case 254 -> c254(); case 255 -> c255(); case 256 -> c256(); case 257 -> c257(); case 258 -> c258(); case 259 -> c259();
            case 260 -> c260(); case 261 -> c261(); case 262 -> c262(); case 263 -> c263(); case 264 -> c264(); case 265 -> c265(); case 266 -> c266(); case 267 -> c267(); case 268 -> c268(); case 269 -> c269();
            case 270 -> c270(); case 271 -> c271(); case 272 -> c272(); case 273 -> c273(); case 274 -> c274(); case 275 -> c275(); case 276 -> c276(); case 277 -> c277(); case 278 -> c278(); case 279 -> c279();
            case 280 -> c280(); case 281 -> c281(); case 282 -> c282(); case 283 -> c283(); case 284 -> c284(); case 285 -> c285(); case 286 -> c286(); case 287 -> c287(); case 288 -> c288(); case 289 -> c289();
            case 290 -> c290(); case 291 -> c291(); case 292 -> c292(); case 293 -> c293(); case 294 -> c294(); case 295 -> c295(); case 296 -> c296(); case 297 -> c297(); case 298 -> c298(); case 299 -> c299();
            default -> { }
        }
    }
    static void part3(int i) {
        switch (i) {
            case 300 -> c300(); case 301 -> c301(); case 302 -> c302(); case 303 -> c303(); case 304 -> c304(); case 305 -> c305(); case 306 -> c306(); case 307 -> c307(); case 308 -> c308(); case 309 -> c309();
            case 310 -> c310(); case 311 -> c311(); case 312 -> c312(); case 313 -> c313(); case 314 -> c314(); case 315 -> c315(); case 316 -> c316(); case 317 -> c317(); case 318 -> c318(); case 319 -> c319();
            case 320 -> c320(); case 321 -> c321(); case 322 -> c322(); case 323 -> c323(); case 324 -> c324(); case 325 -> c325(); case 326 -> c326(); case 327 -> c327(); case 328 -> c328(); case 329 -> c329();
            case 330 -> c330(); case 331 -> c331(); case 332 -> c332(); case 333 -> c333(); case 334 -> c334(); case 335 -> c335(); case 336 -> c336(); case 337 -> c337(); case 338 -> c338(); case 339 -> c339();
            case 340 -> c340(); case 341 -> c341(); case 342 -> c342(); case 343 -> c343(); case 344 -> c344(); case 345 -> c345(); case 346 -> c346(); case 347 -> c347(); case 348 -> c348(); case 349 -> c349();
            case 350 -> c350(); case 351 -> c351(); case 352 -> c352(); case 353 -> c353(); case 354 -> c354(); case 355 -> c355(); case 356 -> c356(); case 357 -> c357(); case 358 -> c358(); case 359 -> c359();
            case 360 -> c360(); case 361 -> c361(); case 362 -> c362(); case 363 -> c363(); case 364 -> c364(); case 365 -> c365(); case 366 -> c366(); case 367 -> c367(); case 368 -> c368(); case 369 -> c369();
            case 370 -> c370(); case 371 -> c371(); case 372 -> c372(); case 373 -> c373(); case 374 -> c374(); case 375 -> c375(); case 376 -> c376(); case 377 -> c377(); case 378 -> c378(); case 379 -> c379();
            case 380 -> c380(); case 381 -> c381(); case 382 -> c382(); case 383 -> c383(); case 384 -> c384(); case 385 -> c385(); case 386 -> c386(); case 387 -> c387(); case 388 -> c388(); case 389 -> c389();
            case 390 -> c390(); case 391 -> c391(); case 392 -> c392(); case 393 -> c393(); case 394 -> c394(); case 395 -> c395(); case 396 -> c396(); case 397 -> c397(); case 398 -> c398(); case 399 -> c399();
            default -> { }
        }
    }
    static void part4(int i) {
        switch (i) {
            case 400 -> c400(); case 401 -> c401(); case 402 -> c402(); case 403 -> c403(); case 404 -> c404(); case 405 -> c405(); case 406 -> c406(); case 407 -> c407(); case 408 -> c408(); case 409 -> c409();
            case 410 -> c410(); case 411 -> c411(); case 412 -> c412(); case 413 -> c413(); case 414 -> c414(); case 415 -> c415(); case 416 -> c416(); case 417 -> c417(); case 418 -> c418(); case 419 -> c419();
            case 420 -> c420(); case 421 -> c421(); case 422 -> c422(); case 423 -> c423(); case 424 -> c424(); case 425 -> c425(); case 426 -> c426(); case 427 -> c427(); case 428 -> c428(); case 429 -> c429();
            case 430 -> c430(); case 431 -> c431(); case 432 -> c432(); case 433 -> c433(); case 434 -> c434(); case 435 -> c435(); case 436 -> c436(); case 437 -> c437(); case 438 -> c438(); case 439 -> c439();
            case 440 -> c440(); case 441 -> c441(); case 442 -> c442(); case 443 -> c443(); case 444 -> c444(); case 445 -> c445(); case 446 -> c446(); case 447 -> c447(); case 448 -> c448(); case 449 -> c449();
            case 450 -> c450(); case 451 -> c451(); case 452 -> c452(); case 453 -> c453(); case 454 -> c454(); case 455 -> c455(); case 456 -> c456(); case 457 -> c457(); case 458 -> c458(); case 459 -> c459();
            case 460 -> c460(); case 461 -> c461(); case 462 -> c462(); case 463 -> c463(); case 464 -> c464(); case 465 -> c465(); case 466 -> c466(); case 467 -> c467(); case 468 -> c468(); case 469 -> c469();
            case 470 -> c470(); case 471 -> c471(); case 472 -> c472(); case 473 -> c473(); case 474 -> c474(); case 475 -> c475(); case 476 -> c476(); case 477 -> c477(); case 478 -> c478(); case 479 -> c479();
            case 480 -> c480(); case 481 -> c481(); case 482 -> c482(); case 483 -> c483(); case 484 -> c484(); case 485 -> c485(); case 486 -> c486(); case 487 -> c487(); case 488 -> c488(); case 489 -> c489();
            case 490 -> c490(); case 491 -> c491(); case 492 -> c492(); case 493 -> c493(); case 494 -> c494(); case 495 -> c495(); case 496 -> c496(); case 497 -> c497(); case 498 -> c498(); case 499 -> c499();
            default -> { }
        }
    }
    static void part5(int i) {
        switch (i) {
            case 500 -> c500(); case 501 -> c501(); case 502 -> c502(); case 503 -> c503(); case 504 -> c504(); case 505 -> c505(); case 506 -> c506(); case 507 -> c507(); case 508 -> c508(); case 509 -> c509();
            case 510 -> c510(); case 511 -> c511(); case 512 -> c512(); case 513 -> c513(); case 514 -> c514(); case 515 -> c515(); case 516 -> c516(); case 517 -> c517(); case 518 -> c518(); case 519 -> c519();
            case 520 -> c520(); case 521 -> c521(); case 522 -> c522(); case 523 -> c523(); case 524 -> c524(); case 525 -> c525(); case 526 -> c526(); case 527 -> c527(); case 528 -> c528();
            default -> { }
        }
    }

    static Object c0() { boolean L = false; return m(L).get(3); } // p + "get"
    static Object c1() { boolean L = false; return m(L).get(-1); } // p + "get-1"
    static Object c2() { boolean L = false; return m(L).set(3, 1); } // p + "set"
    static Object c3() { boolean L = false; m(L).add(4, 1); return 0; } // p + "addi"
    static Object c4() { boolean L = false; m(L).add(-1, 1); return 0; } // p + "addi-"
    static Object c5() { boolean L = false; return m(L).remove(3); } // p + "remove"
    static Object c6() { boolean L = false; return m(L).addAll(null); } // p + "addAll"
    static Object c7() { boolean L = false; return m(L).addAll(4, List.of()); } // p + "addAlli"
    static Object c8() { boolean L = false; return m(L).addAll(1, null); } // p + "addAllinull"
    static Object c9() { boolean L = false; return m(L).addAll(4, null); } // p + "addAll4null"
    static Object c10() { boolean L = false; return L ? new LinkedList<>(null) : new ArrayList<>((Collection<?>) null); } // p + "new"
    static Object c11() { boolean L = false; return m(L).removeAll(null); } // p + "removeAll"
    static Object c12() { boolean L = false; return m(L).retainAll(null); } // p + "retainAll"
    static Object c13() { boolean L = false; return m(L).containsAll(null); } // p + "containsAll"
    static Object c14() { boolean L = false; String s = "getFirst"; List<Object> l = m(L); l.clear(); return switch (s) { case "getFirst" -> l.getFirst(); case "getLast" -> l.getLast(); case "removeFirst" -> l.removeFirst(); default -> l.removeLast(); }; } // p + s
    static Object c15() { boolean L = false; String s = "getLast"; List<Object> l = m(L); l.clear(); return switch (s) { case "getFirst" -> l.getFirst(); case "getLast" -> l.getLast(); case "removeFirst" -> l.removeFirst(); default -> l.removeLast(); }; } // p + s
    static Object c16() { boolean L = false; String s = "removeFirst"; List<Object> l = m(L); l.clear(); return switch (s) { case "getFirst" -> l.getFirst(); case "getLast" -> l.getLast(); case "removeFirst" -> l.removeFirst(); default -> l.removeLast(); }; } // p + s
    static Object c17() { boolean L = false; String s = "removeLast"; List<Object> l = m(L); l.clear(); return switch (s) { case "getFirst" -> l.getFirst(); case "getLast" -> l.getLast(); case "removeFirst" -> l.removeFirst(); default -> l.removeLast(); }; } // p + s
    static Object c18() { boolean L = false; return m(L).toArray((Object[]) null); } // p + "toArray"
    static Object c19() { boolean L = false; return m(L).toArray(new String[0]); } // p + "toArrayStore"
    static Object c20() { boolean L = false; return m(L).toArray(new String[5]); } // p + "toArrayStore5"
    static Object c21() { boolean L = false; List<Object> l = m(L); l.add(0, b); return l.contains(b); } // p + "contains"
    static Object c22() { boolean L = false; return m(L).indexOf(b); } // p + "indexOf"
    static Object c23() { boolean L = false; return m(L).lastIndexOf(b); } // p + "lastIndexOf"
    static Object c24() { boolean L = false; return m(L).remove(b); } // p + "removeO"
    static Object c25() { boolean L = false; List<Object> l = m(L); l.add(0, b); return l.equals(al(1, 2, 3, 4)); } // p + "equals"
    static Object c26() { boolean L = false; List<Object> l = m(L); l.add(0, b); return l.equals(ll(1, 2, 3, 4)); } // p + "equalsLL"
    static Object c27() { boolean L = false; List<Object> l = m(L); l.add(0, b); return l.hashCode(); } // p + "hashCode"
    static Object c28() { boolean L = false; List<Object> l = m(L); l.add(0, b); return l.toString(); } // p + "toString"
    static Object c29() { boolean L = false; List<Object> l = m(L); return l.removeAll(al(b)); } // p + "removeAllBad"
    static Object c30() { boolean L = false; return m(L).retainAll(al(b)); } // p + "retainAllBad"
    static Object c31() { boolean L = false; return m(L).containsAll(al(b)); } // p + "containsAllBad"
    static Object c32() { boolean L = false; final int Q = 0; return m(L).addAll(new BadI<>(Q)); } // p + "addAllBad" + q
    static Object c33() { boolean L = false; final int Q = 0; return L ? new LinkedList<>(new BadI<>(Q)) : new ArrayList<>(new BadI<>(Q)); } // p + "newBad" + q
    static Object c34() { boolean L = false; final int Q = 0; return m(L).equals(new AbstractList<Object>() { public Object get(int i) { return Z.boom(); } public int size() { if (Q == 0) Z.boom(); return 3; } }); } // p + "equalsBad" + q
    static Object c35() { boolean L = false; final int Q = 0; return m(L).containsAll(new BadI<>(Q)); } // p + "containsAllBad" + q
    static Object c36() { boolean L = false; final int Q = 1; return m(L).addAll(new BadI<>(Q)); } // p + "addAllBad" + q
    static Object c37() { boolean L = false; final int Q = 1; return L ? new LinkedList<>(new BadI<>(Q)) : new ArrayList<>(new BadI<>(Q)); } // p + "newBad" + q
    static Object c38() { boolean L = false; final int Q = 1; return m(L).equals(new AbstractList<Object>() { public Object get(int i) { return Z.boom(); } public int size() { if (Q == 0) Z.boom(); return 3; } }); } // p + "equalsBad" + q
    static Object c39() { boolean L = false; final int Q = 1; return m(L).containsAll(new BadI<>(Q)); } // p + "containsAllBad" + q
    static Object c40() { boolean L = false; final int Q = 2; return m(L).addAll(new BadI<>(Q)); } // p + "addAllBad" + q
    static Object c41() { boolean L = false; final int Q = 2; return L ? new LinkedList<>(new BadI<>(Q)) : new ArrayList<>(new BadI<>(Q)); } // p + "newBad" + q
    static Object c42() { boolean L = false; final int Q = 2; return m(L).equals(new AbstractList<Object>() { public Object get(int i) { return Z.boom(); } public int size() { if (Q == 0) Z.boom(); return 3; } }); } // p + "equalsBad" + q
    static Object c43() { boolean L = false; final int Q = 2; return m(L).containsAll(new BadI<>(Q)); } // p + "containsAllBad" + q
    static Object c44() { boolean L = false; List<Object> l = m(L); l.add(null); l.sort(null); return l; } // p + "sortnull"
    static Object c45() { boolean L = false; List<Object> l = m(L); l.sort(new BadC()); return l; } // p + "sortbad"
    static Object c46() { boolean L = false; List<Object> l = al(b, b); l = L ? new LinkedList<>(l) : l; l.sort(null); return l; } // p + "sortbadC"
    static Object c47() { boolean L = false; List<Object> l = m(L); Collections.sort(l, new BadC()); return l; } // p + "Csort"
    static Object c48() { boolean L = false; return m(L).subList(2, 1); } // p + "sub1"
    static Object c49() { boolean L = false; return m(L).subList(0, 4); } // p + "sub2"
    static Object c50() { boolean L = false; return m(L).subList(-1, 2); } // p + "sub3"
    static Object c51() { boolean L = false; var i = m(L).iterator(); while (true) i.next(); } // p + "it.next"
    static Object c52() { boolean L = false; var i = m(L).iterator(); i.remove(); return 0; } // p + "it.remove"
    static Object c53() { boolean L = false; var l = m(L); var i = l.iterator(); l.add(1); return i.next(); } // p + "it.cme"
    static Object c54() { boolean L = false; var l = m(L); var i = l.iterator(); i.next(); l.add(1); i.remove(); return 0; } // p + "it.rcme"
    static Object c55() { boolean L = false; return m(L).listIterator(4); } // p + "li"
    static Object c56() { boolean L = false; return m(L).listIterator(-1); } // p + "li-"
    static Object c57() { boolean L = false; return m(L).listIterator().previous(); } // p + "li.prev"
    static Object c58() { boolean L = false; m(L).listIterator().set(1); return 0; } // p + "li.set"
    static Object c59() { boolean L = false; var i = m(L).listIterator(3); return i.next(); } // p + "li.next"
    static Object c60() { boolean L = false; var l = m(L); var i = l.listIterator(2); l.add(1); return i.previous(); } // p + "li.pcme"
    static Object c61() { boolean L = false; var l = m(L); var i = l.listIterator(2); i.next(); l.add(1); i.set(3); return 0; } // p + "li.scme"
    static Object c62() { boolean L = false; var l = m(L); var i = l.listIterator(2); l.add(1); i.add(3); return 0; } // p + "li.acme"
    static Object c63() { boolean L = false; m(L).listIterator().remove(); return 0; } // p + "li.remove"
    static Object c64() { boolean L = false; return m(L).reversed().get(3); } // p + "reversed"
    static Object c65() { boolean L = false; return u(L).get(2); } // s2 + "get"
    static Object c66() { boolean L = false; return u(L).set(2, 1); } // s2 + "set"
    static Object c67() { boolean L = false; u(L).add(3, 1); return 0; } // s2 + "add"
    static Object c68() { boolean L = false; return u(L).remove(2); } // s2 + "remove"
    static Object c69() { boolean L = false; return u(L).addAll(3, List.of(1)); } // s2 + "addAll"
    static Object c70() { boolean L = false; return u(L).subList(0, 3); } // s2 + "sub"
    static Object c71() { boolean L = false; return u(L).listIterator(3); } // s2 + "li"
    static Object c72() { boolean L = false; var i = u(L).iterator(); while (true) i.next(); } // s2 + "next"
    static Object c73() { boolean L = false; u(L).iterator().remove(); return 0; } // s2 + "itrem"
    static Object c74() { boolean L = false; return u(L).listIterator().previous(); } // s2 + "prev"
    static Object c75() { boolean L = false; var l = u(L); l.clear(); return l.getFirst(); } // s2 + "getFirst"
    static Object c76() { boolean L = false; String c = "size"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c77() { boolean L = false; String c = "get"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c78() { boolean L = false; String c = "set"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c79() { boolean L = false; String c = "add"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c80() { boolean L = false; String c = "addi"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c81() { boolean L = false; String c = "remove"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c82() { boolean L = false; String c = "contains"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c83() { boolean L = false; String c = "toString"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c84() { boolean L = false; String c = "iterator"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c85() { boolean L = false; String c = "equals"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c86() { boolean L = false; String c = "hashCode"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c87() { boolean L = false; String c = "clear"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c88() { boolean L = false; String c = "addAll"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c89() { boolean L = false; String c = "subList"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c90() { boolean L = false; String c = "toArray"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c91() { boolean L = false; String c = "indexOf"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c92() { boolean L = false; String c = "isEmpty"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c93() { boolean L = false; String c = "removeO"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c94() { boolean L = false; String c = "sort"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c95() { boolean L = false; String c = "listIterator"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c96() { boolean L = false; var l = m(L); var v = l.subList(0, 2); var i = v.iterator(); l.add(7); return i.next(); } // s2 + "itcme"
    static Object c97() { boolean L = false; var l = m(L); var v = l.subList(0, 2); var i = v.iterator(); i.next(); l.add(7); i.remove(); return 0; } // s2 + "itcme2"
    static Object c98() { boolean L = false; var l = m(L); l.add(0, b); return l.subList(0, 2).equals(al(1, 2)); } // s2 + "eq"
    static Object c99() { boolean L = false; return u(L).contains(b); } // s2 + "contains"
    static Object c100() { boolean L = false; var l = m(L); l.add(0, b); return l.subList(0, 2).hashCode(); } // s2 + "hash"
    static Object c101() { boolean L = false; var l = m(L); l.add(0, b); return l.subList(0, 2).toString(); } // s2 + "str"
    static Object c102() { boolean L = false; u(L).sort(new BadC()); return 0; } // s2 + "sortb"
    static Object c103() { boolean L = true; return m(L).get(3); } // p + "get"
    static Object c104() { boolean L = true; return m(L).get(-1); } // p + "get-1"
    static Object c105() { boolean L = true; return m(L).set(3, 1); } // p + "set"
    static Object c106() { boolean L = true; m(L).add(4, 1); return 0; } // p + "addi"
    static Object c107() { boolean L = true; m(L).add(-1, 1); return 0; } // p + "addi-"
    static Object c108() { boolean L = true; return m(L).remove(3); } // p + "remove"
    static Object c109() { boolean L = true; return m(L).addAll(null); } // p + "addAll"
    static Object c110() { boolean L = true; return m(L).addAll(4, List.of()); } // p + "addAlli"
    static Object c111() { boolean L = true; return m(L).addAll(1, null); } // p + "addAllinull"
    static Object c112() { boolean L = true; return m(L).addAll(4, null); } // p + "addAll4null"
    static Object c113() { boolean L = true; return L ? new LinkedList<>(null) : new ArrayList<>((Collection<?>) null); } // p + "new"
    static Object c114() { boolean L = true; return m(L).removeAll(null); } // p + "removeAll"
    static Object c115() { boolean L = true; return m(L).retainAll(null); } // p + "retainAll"
    static Object c116() { boolean L = true; return m(L).containsAll(null); } // p + "containsAll"
    static Object c117() { boolean L = true; String s = "getFirst"; List<Object> l = m(L); l.clear(); return switch (s) { case "getFirst" -> l.getFirst(); case "getLast" -> l.getLast(); case "removeFirst" -> l.removeFirst(); default -> l.removeLast(); }; } // p + s
    static Object c118() { boolean L = true; String s = "getLast"; List<Object> l = m(L); l.clear(); return switch (s) { case "getFirst" -> l.getFirst(); case "getLast" -> l.getLast(); case "removeFirst" -> l.removeFirst(); default -> l.removeLast(); }; } // p + s
    static Object c119() { boolean L = true; String s = "removeFirst"; List<Object> l = m(L); l.clear(); return switch (s) { case "getFirst" -> l.getFirst(); case "getLast" -> l.getLast(); case "removeFirst" -> l.removeFirst(); default -> l.removeLast(); }; } // p + s
    static Object c120() { boolean L = true; String s = "removeLast"; List<Object> l = m(L); l.clear(); return switch (s) { case "getFirst" -> l.getFirst(); case "getLast" -> l.getLast(); case "removeFirst" -> l.removeFirst(); default -> l.removeLast(); }; } // p + s
    static Object c121() { boolean L = true; return m(L).toArray((Object[]) null); } // p + "toArray"
    static Object c122() { boolean L = true; return m(L).toArray(new String[0]); } // p + "toArrayStore"
    static Object c123() { boolean L = true; return m(L).toArray(new String[5]); } // p + "toArrayStore5"
    static Object c124() { boolean L = true; List<Object> l = m(L); l.add(0, b); return l.contains(b); } // p + "contains"
    static Object c125() { boolean L = true; return m(L).indexOf(b); } // p + "indexOf"
    static Object c126() { boolean L = true; return m(L).lastIndexOf(b); } // p + "lastIndexOf"
    static Object c127() { boolean L = true; return m(L).remove(b); } // p + "removeO"
    static Object c128() { boolean L = true; List<Object> l = m(L); l.add(0, b); return l.equals(al(1, 2, 3, 4)); } // p + "equals"
    static Object c129() { boolean L = true; List<Object> l = m(L); l.add(0, b); return l.equals(ll(1, 2, 3, 4)); } // p + "equalsLL"
    static Object c130() { boolean L = true; List<Object> l = m(L); l.add(0, b); return l.hashCode(); } // p + "hashCode"
    static Object c131() { boolean L = true; List<Object> l = m(L); l.add(0, b); return l.toString(); } // p + "toString"
    static Object c132() { boolean L = true; List<Object> l = m(L); return l.removeAll(al(b)); } // p + "removeAllBad"
    static Object c133() { boolean L = true; return m(L).retainAll(al(b)); } // p + "retainAllBad"
    static Object c134() { boolean L = true; return m(L).containsAll(al(b)); } // p + "containsAllBad"
    static Object c135() { boolean L = true; final int Q = 0; return m(L).addAll(new BadI<>(Q)); } // p + "addAllBad" + q
    static Object c136() { boolean L = true; final int Q = 0; return L ? new LinkedList<>(new BadI<>(Q)) : new ArrayList<>(new BadI<>(Q)); } // p + "newBad" + q
    static Object c137() { boolean L = true; final int Q = 0; return m(L).equals(new AbstractList<Object>() { public Object get(int i) { return Z.boom(); } public int size() { if (Q == 0) Z.boom(); return 3; } }); } // p + "equalsBad" + q
    static Object c138() { boolean L = true; final int Q = 0; return m(L).containsAll(new BadI<>(Q)); } // p + "containsAllBad" + q
    static Object c139() { boolean L = true; final int Q = 1; return m(L).addAll(new BadI<>(Q)); } // p + "addAllBad" + q
    static Object c140() { boolean L = true; final int Q = 1; return L ? new LinkedList<>(new BadI<>(Q)) : new ArrayList<>(new BadI<>(Q)); } // p + "newBad" + q
    static Object c141() { boolean L = true; final int Q = 1; return m(L).equals(new AbstractList<Object>() { public Object get(int i) { return Z.boom(); } public int size() { if (Q == 0) Z.boom(); return 3; } }); } // p + "equalsBad" + q
    static Object c142() { boolean L = true; final int Q = 1; return m(L).containsAll(new BadI<>(Q)); } // p + "containsAllBad" + q
    static Object c143() { boolean L = true; final int Q = 2; return m(L).addAll(new BadI<>(Q)); } // p + "addAllBad" + q
    static Object c144() { boolean L = true; final int Q = 2; return L ? new LinkedList<>(new BadI<>(Q)) : new ArrayList<>(new BadI<>(Q)); } // p + "newBad" + q
    static Object c145() { boolean L = true; final int Q = 2; return m(L).equals(new AbstractList<Object>() { public Object get(int i) { return Z.boom(); } public int size() { if (Q == 0) Z.boom(); return 3; } }); } // p + "equalsBad" + q
    static Object c146() { boolean L = true; final int Q = 2; return m(L).containsAll(new BadI<>(Q)); } // p + "containsAllBad" + q
    static Object c147() { boolean L = true; List<Object> l = m(L); l.add(null); l.sort(null); return l; } // p + "sortnull"
    static Object c148() { boolean L = true; List<Object> l = m(L); l.sort(new BadC()); return l; } // p + "sortbad"
    static Object c149() { boolean L = true; List<Object> l = al(b, b); l = L ? new LinkedList<>(l) : l; l.sort(null); return l; } // p + "sortbadC"
    static Object c150() { boolean L = true; List<Object> l = m(L); Collections.sort(l, new BadC()); return l; } // p + "Csort"
    static Object c151() { boolean L = true; return m(L).subList(2, 1); } // p + "sub1"
    static Object c152() { boolean L = true; return m(L).subList(0, 4); } // p + "sub2"
    static Object c153() { boolean L = true; return m(L).subList(-1, 2); } // p + "sub3"
    static Object c154() { boolean L = true; var i = m(L).iterator(); while (true) i.next(); } // p + "it.next"
    static Object c155() { boolean L = true; var i = m(L).iterator(); i.remove(); return 0; } // p + "it.remove"
    static Object c156() { boolean L = true; var l = m(L); var i = l.iterator(); l.add(1); return i.next(); } // p + "it.cme"
    static Object c157() { boolean L = true; var l = m(L); var i = l.iterator(); i.next(); l.add(1); i.remove(); return 0; } // p + "it.rcme"
    static Object c158() { boolean L = true; return m(L).listIterator(4); } // p + "li"
    static Object c159() { boolean L = true; return m(L).listIterator(-1); } // p + "li-"
    static Object c160() { boolean L = true; return m(L).listIterator().previous(); } // p + "li.prev"
    static Object c161() { boolean L = true; m(L).listIterator().set(1); return 0; } // p + "li.set"
    static Object c162() { boolean L = true; var i = m(L).listIterator(3); return i.next(); } // p + "li.next"
    static Object c163() { boolean L = true; var l = m(L); var i = l.listIterator(2); l.add(1); return i.previous(); } // p + "li.pcme"
    static Object c164() { boolean L = true; var l = m(L); var i = l.listIterator(2); i.next(); l.add(1); i.set(3); return 0; } // p + "li.scme"
    static Object c165() { boolean L = true; var l = m(L); var i = l.listIterator(2); l.add(1); i.add(3); return 0; } // p + "li.acme"
    static Object c166() { boolean L = true; m(L).listIterator().remove(); return 0; } // p + "li.remove"
    static Object c167() { boolean L = true; return m(L).reversed().get(3); } // p + "reversed"
    static Object c168() { boolean L = true; return u(L).get(2); } // s2 + "get"
    static Object c169() { boolean L = true; return u(L).set(2, 1); } // s2 + "set"
    static Object c170() { boolean L = true; u(L).add(3, 1); return 0; } // s2 + "add"
    static Object c171() { boolean L = true; return u(L).remove(2); } // s2 + "remove"
    static Object c172() { boolean L = true; return u(L).addAll(3, List.of(1)); } // s2 + "addAll"
    static Object c173() { boolean L = true; return u(L).subList(0, 3); } // s2 + "sub"
    static Object c174() { boolean L = true; return u(L).listIterator(3); } // s2 + "li"
    static Object c175() { boolean L = true; var i = u(L).iterator(); while (true) i.next(); } // s2 + "next"
    static Object c176() { boolean L = true; u(L).iterator().remove(); return 0; } // s2 + "itrem"
    static Object c177() { boolean L = true; return u(L).listIterator().previous(); } // s2 + "prev"
    static Object c178() { boolean L = true; var l = u(L); l.clear(); return l.getFirst(); } // s2 + "getFirst"
    static Object c179() { boolean L = true; String c = "size"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c180() { boolean L = true; String c = "get"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c181() { boolean L = true; String c = "set"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c182() { boolean L = true; String c = "add"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c183() { boolean L = true; String c = "addi"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c184() { boolean L = true; String c = "remove"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c185() { boolean L = true; String c = "contains"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c186() { boolean L = true; String c = "toString"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c187() { boolean L = true; String c = "iterator"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c188() { boolean L = true; String c = "equals"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c189() { boolean L = true; String c = "hashCode"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c190() { boolean L = true; String c = "clear"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c191() { boolean L = true; String c = "addAll"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c192() { boolean L = true; String c = "subList"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c193() { boolean L = true; String c = "toArray"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c194() { boolean L = true; String c = "indexOf"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c195() { boolean L = true; String c = "isEmpty"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c196() { boolean L = true; String c = "removeO"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c197() { boolean L = true; String c = "sort"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c198() { boolean L = true; String c = "listIterator"; var l = m(L); var v = l.subList(0, 2); l.add(7); return switch (c) { case "size" -> v.size(); case "get" -> v.get(0); case "set" -> v.set(0, 1); case "add" -> v.add(1); case "addi" -> { v.add(0, 1); yield 0; } case "remove" -> v.remove(0); case "contains" -> v.contains(1); case "toString" -> v.toString(); case "iterator" -> v.iterator(); case "equals" -> v.equals(al(1, 2)); case "hashCode" -> v.hashCode(); case "clear" -> { v.clear(); yield 0; } case "addAll" -> v.addAll(al(1)); case "subList" -> v.subList(0, 1); case "toArray" -> v.toArray(); case "indexOf" -> v.indexOf(1); case "isEmpty" -> v.isEmpty(); case "removeO" -> v.remove((Object) 1); case "sort" -> { v.sort(null); yield 0; } default -> v.listIterator(); }; } // s2 + "cme." + c
    static Object c199() { boolean L = true; var l = m(L); var v = l.subList(0, 2); var i = v.iterator(); l.add(7); return i.next(); } // s2 + "itcme"
    static Object c200() { boolean L = true; var l = m(L); var v = l.subList(0, 2); var i = v.iterator(); i.next(); l.add(7); i.remove(); return 0; } // s2 + "itcme2"
    static Object c201() { boolean L = true; var l = m(L); l.add(0, b); return l.subList(0, 2).equals(al(1, 2)); } // s2 + "eq"
    static Object c202() { boolean L = true; return u(L).contains(b); } // s2 + "contains"
    static Object c203() { boolean L = true; var l = m(L); l.add(0, b); return l.subList(0, 2).hashCode(); } // s2 + "hash"
    static Object c204() { boolean L = true; var l = m(L); l.add(0, b); return l.subList(0, 2).toString(); } // s2 + "str"
    static Object c205() { boolean L = true; u(L).sort(new BadC()); return 0; } // s2 + "sortb"
    static Object c206() { return new ArrayList<>(-1); } // "al.cap" {}
    static Object c207() { new My<>(al(1, 2, 3)).rr(2, 1); return 0; } // "my.rr" {}
    static Object c208() { new My<>(al(1, 2, 3)).rr(1, 4); return 0; } // "my.rr2" {}
    static Object c209() { String c = "remove"; var l = new LinkedList<Object>(); return switch (c) { case "remove" -> l.remove(); case "element" -> l.element(); case "pop" -> l.pop(); case "getFirst" -> l.getFirst(); case "getLast" -> l.getLast(); case "removeFirst" -> l.removeFirst(); case "removeLast" -> l.removeLast(); case "poll" -> l.poll(); case "peek" -> l.peek(); case "pollFirst" -> l.pollFirst(); case "pollLast" -> l.pollLast(); case "peekFirst" -> l.peekFirst(); default -> l.peekLast(); }; } // "ll." + c {'c': '"remove"'}
    static Object c210() { String c = "element"; var l = new LinkedList<Object>(); return switch (c) { case "remove" -> l.remove(); case "element" -> l.element(); case "pop" -> l.pop(); case "getFirst" -> l.getFirst(); case "getLast" -> l.getLast(); case "removeFirst" -> l.removeFirst(); case "removeLast" -> l.removeLast(); case "poll" -> l.poll(); case "peek" -> l.peek(); case "pollFirst" -> l.pollFirst(); case "pollLast" -> l.pollLast(); case "peekFirst" -> l.peekFirst(); default -> l.peekLast(); }; } // "ll." + c {'c': '"element"'}
    static Object c211() { String c = "pop"; var l = new LinkedList<Object>(); return switch (c) { case "remove" -> l.remove(); case "element" -> l.element(); case "pop" -> l.pop(); case "getFirst" -> l.getFirst(); case "getLast" -> l.getLast(); case "removeFirst" -> l.removeFirst(); case "removeLast" -> l.removeLast(); case "poll" -> l.poll(); case "peek" -> l.peek(); case "pollFirst" -> l.pollFirst(); case "pollLast" -> l.pollLast(); case "peekFirst" -> l.peekFirst(); default -> l.peekLast(); }; } // "ll." + c {'c': '"pop"'}
    static Object c212() { String c = "getFirst"; var l = new LinkedList<Object>(); return switch (c) { case "remove" -> l.remove(); case "element" -> l.element(); case "pop" -> l.pop(); case "getFirst" -> l.getFirst(); case "getLast" -> l.getLast(); case "removeFirst" -> l.removeFirst(); case "removeLast" -> l.removeLast(); case "poll" -> l.poll(); case "peek" -> l.peek(); case "pollFirst" -> l.pollFirst(); case "pollLast" -> l.pollLast(); case "peekFirst" -> l.peekFirst(); default -> l.peekLast(); }; } // "ll." + c {'c': '"getFirst"'}
    static Object c213() { String c = "getLast"; var l = new LinkedList<Object>(); return switch (c) { case "remove" -> l.remove(); case "element" -> l.element(); case "pop" -> l.pop(); case "getFirst" -> l.getFirst(); case "getLast" -> l.getLast(); case "removeFirst" -> l.removeFirst(); case "removeLast" -> l.removeLast(); case "poll" -> l.poll(); case "peek" -> l.peek(); case "pollFirst" -> l.pollFirst(); case "pollLast" -> l.pollLast(); case "peekFirst" -> l.peekFirst(); default -> l.peekLast(); }; } // "ll." + c {'c': '"getLast"'}
    static Object c214() { String c = "removeFirst"; var l = new LinkedList<Object>(); return switch (c) { case "remove" -> l.remove(); case "element" -> l.element(); case "pop" -> l.pop(); case "getFirst" -> l.getFirst(); case "getLast" -> l.getLast(); case "removeFirst" -> l.removeFirst(); case "removeLast" -> l.removeLast(); case "poll" -> l.poll(); case "peek" -> l.peek(); case "pollFirst" -> l.pollFirst(); case "pollLast" -> l.pollLast(); case "peekFirst" -> l.peekFirst(); default -> l.peekLast(); }; } // "ll." + c {'c': '"removeFirst"'}
    static Object c215() { String c = "removeLast"; var l = new LinkedList<Object>(); return switch (c) { case "remove" -> l.remove(); case "element" -> l.element(); case "pop" -> l.pop(); case "getFirst" -> l.getFirst(); case "getLast" -> l.getLast(); case "removeFirst" -> l.removeFirst(); case "removeLast" -> l.removeLast(); case "poll" -> l.poll(); case "peek" -> l.peek(); case "pollFirst" -> l.pollFirst(); case "pollLast" -> l.pollLast(); case "peekFirst" -> l.peekFirst(); default -> l.peekLast(); }; } // "ll." + c {'c': '"removeLast"'}
    static Object c216() { String c = "poll"; var l = new LinkedList<Object>(); return switch (c) { case "remove" -> l.remove(); case "element" -> l.element(); case "pop" -> l.pop(); case "getFirst" -> l.getFirst(); case "getLast" -> l.getLast(); case "removeFirst" -> l.removeFirst(); case "removeLast" -> l.removeLast(); case "poll" -> l.poll(); case "peek" -> l.peek(); case "pollFirst" -> l.pollFirst(); case "pollLast" -> l.pollLast(); case "peekFirst" -> l.peekFirst(); default -> l.peekLast(); }; } // "ll." + c {'c': '"poll"'}
    static Object c217() { String c = "peek"; var l = new LinkedList<Object>(); return switch (c) { case "remove" -> l.remove(); case "element" -> l.element(); case "pop" -> l.pop(); case "getFirst" -> l.getFirst(); case "getLast" -> l.getLast(); case "removeFirst" -> l.removeFirst(); case "removeLast" -> l.removeLast(); case "poll" -> l.poll(); case "peek" -> l.peek(); case "pollFirst" -> l.pollFirst(); case "pollLast" -> l.pollLast(); case "peekFirst" -> l.peekFirst(); default -> l.peekLast(); }; } // "ll." + c {'c': '"peek"'}
    static Object c218() { String c = "pollFirst"; var l = new LinkedList<Object>(); return switch (c) { case "remove" -> l.remove(); case "element" -> l.element(); case "pop" -> l.pop(); case "getFirst" -> l.getFirst(); case "getLast" -> l.getLast(); case "removeFirst" -> l.removeFirst(); case "removeLast" -> l.removeLast(); case "poll" -> l.poll(); case "peek" -> l.peek(); case "pollFirst" -> l.pollFirst(); case "pollLast" -> l.pollLast(); case "peekFirst" -> l.peekFirst(); default -> l.peekLast(); }; } // "ll." + c {'c': '"pollFirst"'}
    static Object c219() { String c = "pollLast"; var l = new LinkedList<Object>(); return switch (c) { case "remove" -> l.remove(); case "element" -> l.element(); case "pop" -> l.pop(); case "getFirst" -> l.getFirst(); case "getLast" -> l.getLast(); case "removeFirst" -> l.removeFirst(); case "removeLast" -> l.removeLast(); case "poll" -> l.poll(); case "peek" -> l.peek(); case "pollFirst" -> l.pollFirst(); case "pollLast" -> l.pollLast(); case "peekFirst" -> l.peekFirst(); default -> l.peekLast(); }; } // "ll." + c {'c': '"pollLast"'}
    static Object c220() { String c = "peekFirst"; var l = new LinkedList<Object>(); return switch (c) { case "remove" -> l.remove(); case "element" -> l.element(); case "pop" -> l.pop(); case "getFirst" -> l.getFirst(); case "getLast" -> l.getLast(); case "removeFirst" -> l.removeFirst(); case "removeLast" -> l.removeLast(); case "poll" -> l.poll(); case "peek" -> l.peek(); case "pollFirst" -> l.pollFirst(); case "pollLast" -> l.pollLast(); case "peekFirst" -> l.peekFirst(); default -> l.peekLast(); }; } // "ll." + c {'c': '"peekFirst"'}
    static Object c221() { String c = "peekLast"; var l = new LinkedList<Object>(); return switch (c) { case "remove" -> l.remove(); case "element" -> l.element(); case "pop" -> l.pop(); case "getFirst" -> l.getFirst(); case "getLast" -> l.getLast(); case "removeFirst" -> l.removeFirst(); case "removeLast" -> l.removeLast(); case "poll" -> l.poll(); case "peek" -> l.peek(); case "pollFirst" -> l.pollFirst(); case "pollLast" -> l.pollLast(); case "peekFirst" -> l.peekFirst(); default -> l.peekLast(); }; } // "ll." + c {'c': '"peekLast"'}
    static Object c222() { return new LinkedList<>().descendingIterator().next(); } // "ll.dnext" {}
    static Object c223() { return new LinkedList<>(al(1)).removeFirstOccurrence(new Bad()); } // "ll.rfo" {}
    static Object c224() { return new LinkedList<>(al(1)).removeLastOccurrence(new Bad()); } // "ll.rlo" {}
    static Object c225() { return new SC(0).getFirst(); } // sc.getFirst0
    static Object c226() { return new SC(1).removeFirst(); } // sc.removeFirst1
    static Object c227() { return new SC(3).getFirst(); } // sc.getFirst3
    static Object c228() { return new SC(0).add(1); } // ac.add
    static Object c229() { return List.of(1,1,(Object) null); } // of3last
    static Object c230() { return List.of(1,1,1,1,1,(Object) null); } // of6last
    static Object c231() { return List.of(1,1,1,1,1,1,1,1,(Object) null); } // of9last
    static Object c232() { return List.of(new Object[]{1,null}); } // ofarr2
    static Object c233() { List<Object> l = L.<Object>w(List.of()); return l.get(3); } // of0.get
    static Object c234() { List<Object> l = L.<Object>w(List.of()); l.add(9, 1); return 0; } // of0.addi9
    static Object c235() { List<Object> l = L.<Object>w(List.of()); return l.addAll(Arrays.asList()); } // of0.addAll0
    static Object c236() { List<Object> l = L.<Object>w(List.of()); return l.removeAll(null); } // of0.removeAllnull
    static Object c237() { List<Object> l = L.<Object>w(List.of()); l.sort(null); return 0; } // of0.sort
    static Object c238() { List<Object> l = L.<Object>w(List.of()); return l.removeFirst(); } // of0.removeFirst
    static Object c239() { List<Object> l = L.<Object>w(List.of()); var i = l.iterator(); while (true) i.next(); } // of0.next
    static Object c240() { List<Object> l = L.<Object>w(List.of()); var i = l.listIterator(); i.next(); i.set(1); return 0; } // of0.liset
    static Object c241() { List<Object> l = L.<Object>w(List.of()); return l.reversed().get(9); } // of0.reversedget
    static Object c242() { List<Object> l = L.<Object>w(List.of()); return l.subList(0, 0).getClass(); } // of0.subclass
    static Object c243() { List<Object> l = L.<Object>w(List.of()); return l.toString(); } // of0.tostr
    static Object c244() { List<Object> l = L.<Object>w(List.of(1)); return l.set(0, 1); } // of1.set
    static Object c245() { List<Object> l = L.<Object>w(List.of(1)); return l.remove(9); } // of1.remove9
    static Object c246() { List<Object> l = L.<Object>w(List.of(1)); return l.addAll(9, Arrays.asList(1)); } // of1.addAlli9
    static Object c247() { List<Object> l = L.<Object>w(List.of(1)); return l.containsAll(null); } // of1.containsAllnull
    static Object c248() { List<Object> l = L.<Object>w(List.of(1)); return l.subList(0, 9); } // of1.sub2
    static Object c249() { List<Object> l = L.<Object>w(List.of(1)); return l.getFirst(); } // of1.getFirst
    static Object c250() { List<Object> l = L.<Object>w(List.of(1)); return l.listIterator(0).previous(); } // of1.prev
    static Object c251() { List<Object> l = L.<Object>w(List.of(1)); var i = l.listIterator(); i.add(1); return l.size(); } // of1.liadd
    static Object c252() { List<Object> l = L.<Object>w(List.of(1)); return l.reversed().getFirst(); } // of1.revfirst
    static Object c253() { List<Object> l = L.<Object>w(List.of(1)); return l.reversed().getClass(); } // of1.revclass
    static Object c254() { List<Object> l = L.<Object>w(List.of(1)); return l.subList(0, 0); } // of1.subof
    static Object c255() { List<Object> l = L.<Object>w(List.of(1,2)); return l.add(1); } // of2.add
    static Object c256() { List<Object> l = L.<Object>w(List.of(1,2)); return l.remove((Object) 9); } // of2.removeO9
    static Object c257() { List<Object> l = L.<Object>w(List.of(1,2)); l.clear(); return l.size(); } // of2.clear
    static Object c258() { List<Object> l = L.<Object>w(List.of(1,2)); return l.indexOf(null); } // of2.indexOf
    static Object c259() { List<Object> l = L.<Object>w(List.of(1,2)); l.addFirst(1); return 0; } // of2.addFirst
    static Object c260() { List<Object> l = L.<Object>w(List.of(1,2)); return l.listIterator(9); } // of2.li9
    static Object c261() { List<Object> l = L.<Object>w(List.of(1,2)); var i = l.iterator(); i.next(); i.remove(); return 0; } // of2.itrem
    static Object c262() { List<Object> l = L.<Object>w(List.of(1,2)); return l.toArray(new String[0]); } // of2.toArrayS
    static Object c263() { List<Object> l = L.<Object>w(List.of(1,2)); return l.iterator().getClass(); } // of2.itclass
    static Object c264() { List<Object> l = L.<Object>w(List.of(1,2)); return l.reversed().reversed() == l; } // of2.revrevsame
    static Object c265() { List<Object> l = L.<Object>w(List.of(1,2,3)); return l.get(3); } // of3.get
    static Object c266() { List<Object> l = L.<Object>w(List.of(1,2,3)); l.add(9, 1); return 0; } // of3.addi9
    static Object c267() { List<Object> l = L.<Object>w(List.of(1,2,3)); return l.addAll(Arrays.asList()); } // of3.addAll0
    static Object c268() { List<Object> l = L.<Object>w(List.of(1,2,3)); return l.removeAll(null); } // of3.removeAllnull
    static Object c269() { List<Object> l = L.<Object>w(List.of(1,2,3)); l.sort(null); return 0; } // of3.sort
    static Object c270() { List<Object> l = L.<Object>w(List.of(1,2,3)); return l.removeFirst(); } // of3.removeFirst
    static Object c271() { List<Object> l = L.<Object>w(List.of(1,2,3)); var i = l.iterator(); while (true) i.next(); } // of3.next
    static Object c272() { List<Object> l = L.<Object>w(List.of(1,2,3)); var i = l.listIterator(); i.next(); i.set(1); return 0; } // of3.liset
    static Object c273() { List<Object> l = L.<Object>w(List.of(1,2,3)); return l.reversed().get(9); } // of3.reversedget
    static Object c274() { List<Object> l = L.<Object>w(List.of(1,2,3)); return l.subList(0, 0).getClass(); } // of3.subclass
    static Object c275() { List<Object> l = L.<Object>w(List.of(1,2,3)); return l.toString(); } // of3.tostr
    static Object c276() { List<Object> l = L.<Object>w(List.of(1,2,3).subList(0,2)); return l.set(0, 1); } // ofsub.set
    static Object c277() { List<Object> l = L.<Object>w(List.of(1,2,3).subList(0,2)); return l.remove(9); } // ofsub.remove9
    static Object c278() { List<Object> l = L.<Object>w(List.of(1,2,3).subList(0,2)); return l.addAll(9, Arrays.asList(1)); } // ofsub.addAlli9
    static Object c279() { List<Object> l = L.<Object>w(List.of(1,2,3).subList(0,2)); return l.containsAll(null); } // ofsub.containsAllnull
    static Object c280() { List<Object> l = L.<Object>w(List.of(1,2,3).subList(0,2)); return l.subList(0, 9); } // ofsub.sub2
    static Object c281() { List<Object> l = L.<Object>w(List.of(1,2,3).subList(0,2)); return l.getFirst(); } // ofsub.getFirst
    static Object c282() { List<Object> l = L.<Object>w(List.of(1,2,3).subList(0,2)); return l.listIterator(0).previous(); } // ofsub.prev
    static Object c283() { List<Object> l = L.<Object>w(List.of(1,2,3).subList(0,2)); var i = l.listIterator(); i.add(1); return l.size(); } // ofsub.liadd
    static Object c284() { List<Object> l = L.<Object>w(List.of(1,2,3).subList(0,2)); return l.reversed().getFirst(); } // ofsub.revfirst
    static Object c285() { List<Object> l = L.<Object>w(List.of(1,2,3).subList(0,2)); return l.reversed().getClass(); } // ofsub.revclass
    static Object c286() { List<Object> l = L.<Object>w(List.of(1,2,3).subList(0,2)); return l.subList(0, 0); } // ofsub.subof
    static Object c287() { List<Object> l = L.<Object>w(List.of(1,2).subList(0,2)); return l.add(1); } // ofsub2.add
    static Object c288() { List<Object> l = L.<Object>w(List.of(1,2).subList(0,2)); return l.remove((Object) 9); } // ofsub2.removeO9
    static Object c289() { List<Object> l = L.<Object>w(List.of(1,2).subList(0,2)); l.clear(); return l.size(); } // ofsub2.clear
    static Object c290() { List<Object> l = L.<Object>w(List.of(1,2).subList(0,2)); return l.indexOf(null); } // ofsub2.indexOf
    static Object c291() { List<Object> l = L.<Object>w(List.of(1,2).subList(0,2)); l.addFirst(1); return 0; } // ofsub2.addFirst
    static Object c292() { List<Object> l = L.<Object>w(List.of(1,2).subList(0,2)); return l.listIterator(9); } // ofsub2.li9
    static Object c293() { List<Object> l = L.<Object>w(List.of(1,2).subList(0,2)); var i = l.iterator(); i.next(); i.remove(); return 0; } // ofsub2.itrem
    static Object c294() { List<Object> l = L.<Object>w(List.of(1,2).subList(0,2)); return l.toArray(new String[0]); } // ofsub2.toArrayS
    static Object c295() { List<Object> l = L.<Object>w(List.of(1,2).subList(0,2)); return l.iterator().getClass(); } // ofsub2.itclass
    static Object c296() { List<Object> l = L.<Object>w(List.of(1,2).subList(0,2)); return l.reversed().reversed() == l; } // ofsub2.revrevsame
    static Object c297() { List<Object> l = L.<Object>w(List.of(1,2).reversed()); return l.get(3); } // ofrev.get
    static Object c298() { List<Object> l = L.<Object>w(List.of(1,2).reversed()); l.add(9, 1); return 0; } // ofrev.addi9
    static Object c299() { List<Object> l = L.<Object>w(List.of(1,2).reversed()); return l.addAll(Arrays.asList()); } // ofrev.addAll0
    static Object c300() { List<Object> l = L.<Object>w(List.of(1,2).reversed()); return l.removeAll(null); } // ofrev.removeAllnull
    static Object c301() { List<Object> l = L.<Object>w(List.of(1,2).reversed()); l.sort(null); return 0; } // ofrev.sort
    static Object c302() { List<Object> l = L.<Object>w(List.of(1,2).reversed()); return l.removeFirst(); } // ofrev.removeFirst
    static Object c303() { List<Object> l = L.<Object>w(List.of(1,2).reversed()); var i = l.iterator(); while (true) i.next(); } // ofrev.next
    static Object c304() { List<Object> l = L.<Object>w(List.of(1,2).reversed()); var i = l.listIterator(); i.next(); i.set(1); return 0; } // ofrev.liset
    static Object c305() { List<Object> l = L.<Object>w(List.of(1,2).reversed()); return l.reversed().get(9); } // ofrev.reversedget
    static Object c306() { List<Object> l = L.<Object>w(List.of(1,2).reversed()); return l.subList(0, 0).getClass(); } // ofrev.subclass
    static Object c307() { List<Object> l = L.<Object>w(List.of(1,2).reversed()); return l.toString(); } // ofrev.tostr
    static Object c308() { List<Object> l = L.<Object>w(Arrays.asList(1,2,3)); return l.set(0, 1); } // as.set
    static Object c309() { List<Object> l = L.<Object>w(Arrays.asList(1,2,3)); return l.remove(9); } // as.remove9
    static Object c310() { List<Object> l = L.<Object>w(Arrays.asList(1,2,3)); return l.addAll(9, Arrays.asList(1)); } // as.addAlli9
    static Object c311() { List<Object> l = L.<Object>w(Arrays.asList(1,2,3)); return l.containsAll(null); } // as.containsAllnull
    static Object c312() { List<Object> l = L.<Object>w(Arrays.asList(1,2,3)); return l.subList(0, 9); } // as.sub2
    static Object c313() { List<Object> l = L.<Object>w(Arrays.asList(1,2,3)); return l.getFirst(); } // as.getFirst
    static Object c314() { List<Object> l = L.<Object>w(Arrays.asList(1,2,3)); var i = l.iterator(); i.next(); i.remove(); return 0; } // as.itrem
    static Object c315() { List<Object> l = L.<Object>w(Arrays.asList(1,2,3)); return l.reversed().get(9); } // as.reversedget
    static Object c316() { List<Object> l = L.<Object>w(Arrays.asList(1,2,3)); return l.subList(0, 0).getClass(); } // as.subclass
    static Object c317() { List<Object> l = L.<Object>w(Arrays.asList(1,2,3)); return l.toString(); } // as.tostr
    static Object c318() { List<Object> l = L.<Object>w(Arrays.asList(1,2).reversed()); return l.set(0, 1); } // asrev.set
    static Object c319() { List<Object> l = L.<Object>w(Arrays.asList(1,2).reversed()); return l.remove(9); } // asrev.remove9
    static Object c320() { List<Object> l = L.<Object>w(Arrays.asList(1,2).reversed()); return l.addAll(9, Arrays.asList(1)); } // asrev.addAlli9
    static Object c321() { List<Object> l = L.<Object>w(Arrays.asList(1,2).reversed()); return l.containsAll(null); } // asrev.containsAllnull
    static Object c322() { List<Object> l = L.<Object>w(Arrays.asList(1,2).reversed()); return l.subList(0, 9); } // asrev.sub2
    static Object c323() { List<Object> l = L.<Object>w(Arrays.asList(1,2).reversed()); return l.getFirst(); } // asrev.getFirst
    static Object c324() { List<Object> l = L.<Object>w(Arrays.asList(1,2).reversed()); var i = l.listIterator(); i.next(); i.remove(); return 0; } // asrev.lirem
    static Object c325() { List<Object> l = L.<Object>w(Arrays.asList(1,2).reversed()); return l.reversed().getLast(); } // asrev.revlast
    static Object c326() { List<Object> l = L.<Object>w(Arrays.asList(1,2).reversed()); return l.subList(0, 0).subList(0, 0).getClass(); } // asrev.subsub
    static Object c327() { List<Object> l = L.<Object>w(Arrays.asList(1,2).reversed()); return l.hashCode(); } // asrev.hash
    static Object c328() { List<Object> l = L.<Object>w(Arrays.asList(1,2,3).subList(0,2)); return l.set(9, 1); } // assub.set9
    static Object c329() { List<Object> l = L.<Object>w(Arrays.asList(1,2,3).subList(0,2)); return l.remove((Object) 1); } // assub.removeO
    static Object c330() { List<Object> l = L.<Object>w(Arrays.asList(1,2,3).subList(0,2)); return l.addAll(null); } // assub.addAllnull
    static Object c331() { List<Object> l = L.<Object>w(Arrays.asList(1,2,3).subList(0,2)); return l.contains(null); } // assub.contains
    static Object c332() { List<Object> l = L.<Object>w(Arrays.asList(1,2,3).subList(0,2)); return l.subList(-1, 0); } // assub.sub3
    static Object c333() { List<Object> l = L.<Object>w(Arrays.asList(1,2,3).subList(0,2)); return l.getLast(); } // assub.getLast
    static Object c334() { List<Object> l = L.<Object>w(Arrays.asList(1,2,3).subList(0,2)); l.iterator().remove(); return 0; } // assub.itrem0
    static Object c335() { List<Object> l = L.<Object>w(Arrays.asList(1,2,3).subList(0,2)); return l.toArray((Object[]) null); } // assub.toArraynull
    static Object c336() { List<Object> l = L.<Object>w(Arrays.asList(1,2,3).subList(0,2)); return l.getClass(); } // assub.class
    static Object c337() { List<Object> l = L.<Object>w(Arrays.asList(1,2,3).subList(0,2)); return l.reversed().reversed().getClass(); } // assub.revrevclass
    static Object c338() { List<Object> l = L.<Object>w(Arrays.asList(1,2,3).subList(0,2)); Collections.sort((List) l); return l; } // assub.collshuffle
    static Object c339() { List<Object> l = L.<Object>w(Collections.nCopies(3, 1)); l.add(0, 1); return 0; } // nc.addi
    static Object c340() { List<Object> l = L.<Object>w(Collections.nCopies(3, 1)); return l.addAll(Arrays.asList(1)); } // nc.addAll
    static Object c341() { List<Object> l = L.<Object>w(Collections.nCopies(3, 1)); return l.removeAll(Arrays.asList(1)); } // nc.removeAll
    static Object c342() { List<Object> l = L.<Object>w(Collections.nCopies(3, 1)); return l.lastIndexOf(null); } // nc.lastIndexOf
    static Object c343() { List<Object> l = L.<Object>w(Collections.nCopies(3, 1)); l.addLast(1); return 0; } // nc.addLast
    static Object c344() { List<Object> l = L.<Object>w(Collections.nCopies(3, 1)); return l.listIterator(-1); } // nc.li-
    static Object c345() { List<Object> l = L.<Object>w(Collections.nCopies(3, 1)); var i = l.listIterator(); i.add(1); return l.size(); } // nc.liadd
    static Object c346() { List<Object> l = L.<Object>w(Collections.nCopies(3, 1)); return l.reversed().getFirst(); } // nc.revfirst
    static Object c347() { List<Object> l = L.<Object>w(Collections.nCopies(3, 1)); return l.reversed().getClass(); } // nc.revclass
    static Object c348() { List<Object> l = L.<Object>w(Collections.nCopies(3, 1)); return l.subList(0, 0); } // nc.subof
    static Object c349() { List<Object> l = L.<Object>w(Collections.nCopies(3, 1).subList(0,2)); return l.add(1); } // ncsub.add
    static Object c350() { List<Object> l = L.<Object>w(Collections.nCopies(3, 1).subList(0,2)); return l.remove((Object) 9); } // ncsub.removeO9
    static Object c351() { List<Object> l = L.<Object>w(Collections.nCopies(3, 1).subList(0,2)); l.clear(); return l.size(); } // ncsub.clear
    static Object c352() { List<Object> l = L.<Object>w(Collections.nCopies(3, 1).subList(0,2)); return l.indexOf(null); } // ncsub.indexOf
    static Object c353() { List<Object> l = L.<Object>w(Collections.nCopies(3, 1).subList(0,2)); l.addFirst(1); return 0; } // ncsub.addFirst
    static Object c354() { List<Object> l = L.<Object>w(Collections.nCopies(3, 1).subList(0,2)); return l.listIterator(9); } // ncsub.li9
    static Object c355() { List<Object> l = L.<Object>w(Collections.nCopies(3, 1).subList(0,2)); var i = l.listIterator(); i.set(1); return 0; } // ncsub.liset0
    static Object c356() { List<Object> l = L.<Object>w(Collections.nCopies(3, 1).subList(0,2)); return l.reversed().getLast(); } // ncsub.revlast
    static Object c357() { List<Object> l = L.<Object>w(Collections.nCopies(3, 1).subList(0,2)); return l.subList(0, 0).subList(0, 0).getClass(); } // ncsub.subsub
    static Object c358() { List<Object> l = L.<Object>w(Collections.nCopies(3, 1).subList(0,2)); return l.hashCode(); } // ncsub.hash
    static Object c359() { List<Object> l = L.<Object>w(Collections.emptyList()); return l.set(9, 1); } // empty.set9
    static Object c360() { List<Object> l = L.<Object>w(Collections.emptyList()); return l.remove((Object) 1); } // empty.removeO
    static Object c361() { List<Object> l = L.<Object>w(Collections.emptyList()); return l.addAll(null); } // empty.addAllnull
    static Object c362() { List<Object> l = L.<Object>w(Collections.emptyList()); return l.contains(null); } // empty.contains
    static Object c363() { List<Object> l = L.<Object>w(Collections.emptyList()); return l.subList(-1, 0); } // empty.sub3
    static Object c364() { List<Object> l = L.<Object>w(Collections.emptyList()); return l.getLast(); } // empty.getLast
    static Object c365() { List<Object> l = L.<Object>w(Collections.emptyList()); var i = l.listIterator(); i.next(); i.remove(); return 0; } // empty.lirem
    static Object c366() { List<Object> l = L.<Object>w(Collections.emptyList()); return l.toArray(new String[9]); } // empty.toArrayS9
    static Object c367() { List<Object> l = L.<Object>w(Collections.emptyList()); return l.listIterator().getClass(); } // empty.liclass
    static Object c368() { List<Object> l = L.<Object>w(Collections.emptyList()); return l instanceof RandomAccess; } // empty.ra
    static Object c369() { List<Object> l = L.<Object>w(Collections.singletonList(1)); return l.get(-1); } // single.get-
    static Object c370() { List<Object> l = L.<Object>w(Collections.singletonList(1)); return l.remove(0); } // single.remove
    static Object c371() { List<Object> l = L.<Object>w(Collections.singletonList(1)); return l.addAll(0, Arrays.asList(1)); } // single.addAlli
    static Object c372() { List<Object> l = L.<Object>w(Collections.singletonList(1)); return l.retainAll(Arrays.asList(9)); } // single.retainAll
    static Object c373() { List<Object> l = L.<Object>w(Collections.singletonList(1)); return l.subList(1, 0); } // single.sub1
    static Object c374() { List<Object> l = L.<Object>w(Collections.singletonList(1)); return l.removeLast(); } // single.removeLast
    static Object c375() { List<Object> l = L.<Object>w(Collections.singletonList(1)); l.iterator().remove(); return 0; } // single.itrem0
    static Object c376() { List<Object> l = L.<Object>w(Collections.singletonList(1)); return l.toArray((Object[]) null); } // single.toArraynull
    static Object c377() { List<Object> l = L.<Object>w(Collections.singletonList(1)); return l.getClass(); } // single.class
    static Object c378() { List<Object> l = L.<Object>w(Collections.singletonList(1)); return l.reversed().reversed().getClass(); } // single.revrevclass
    static Object c379() { List<Object> l = L.<Object>w(Collections.singletonList(1)); Collections.sort((List) l); return l; } // single.collshuffle
    static Object c380() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2)))); l.add(0, 1); return 0; } // un.addi
    static Object c381() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2)))); return l.addAll(Arrays.asList(1)); } // un.addAll
    static Object c382() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2)))); return l.removeAll(Arrays.asList(1)); } // un.removeAll
    static Object c383() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2)))); return l.lastIndexOf(null); } // un.lastIndexOf
    static Object c384() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2)))); l.addLast(1); return 0; } // un.addLast
    static Object c385() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2)))); return l.listIterator(-1); } // un.li-
    static Object c386() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2)))); var i = l.listIterator(); i.next(); i.remove(); return 0; } // un.lirem
    static Object c387() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2)))); return l.toArray(new String[9]); } // un.toArrayS9
    static Object c388() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2)))); return l.listIterator().getClass(); } // un.liclass
    static Object c389() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2)))); return l instanceof RandomAccess; } // un.ra
    static Object c390() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new LinkedList<>(Arrays.asList(1,2)))); return l.get(-1); } // unl.get-
    static Object c391() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new LinkedList<>(Arrays.asList(1,2)))); return l.remove(0); } // unl.remove
    static Object c392() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new LinkedList<>(Arrays.asList(1,2)))); return l.addAll(0, Arrays.asList(1)); } // unl.addAlli
    static Object c393() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new LinkedList<>(Arrays.asList(1,2)))); return l.retainAll(Arrays.asList(9)); } // unl.retainAll
    static Object c394() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new LinkedList<>(Arrays.asList(1,2)))); return l.subList(1, 0); } // unl.sub1
    static Object c395() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new LinkedList<>(Arrays.asList(1,2)))); return l.removeLast(); } // unl.removeLast
    static Object c396() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new LinkedList<>(Arrays.asList(1,2)))); var i = l.listIterator(l.size()); return i.next(); } // unl.lnext
    static Object c397() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new LinkedList<>(Arrays.asList(1,2)))); var i = l.listIterator(); i.set(1); return 0; } // unl.liset0
    static Object c398() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new LinkedList<>(Arrays.asList(1,2)))); return l.reversed().getLast(); } // unl.revlast
    static Object c399() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new LinkedList<>(Arrays.asList(1,2)))); return l.subList(0, 0).subList(0, 0).getClass(); } // unl.subsub
    static Object c400() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new LinkedList<>(Arrays.asList(1,2)))); return l.hashCode(); } // unl.hash
    static Object c401() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2,3))).subList(0,2)); return l.set(9, 1); } // unsub.set9
    static Object c402() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2,3))).subList(0,2)); return l.remove((Object) 1); } // unsub.removeO
    static Object c403() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2,3))).subList(0,2)); return l.addAll(null); } // unsub.addAllnull
    static Object c404() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2,3))).subList(0,2)); return l.contains(null); } // unsub.contains
    static Object c405() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2,3))).subList(0,2)); return l.subList(-1, 0); } // unsub.sub3
    static Object c406() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2,3))).subList(0,2)); return l.getLast(); } // unsub.getLast
    static Object c407() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2,3))).subList(0,2)); l.iterator().remove(); return 0; } // unsub.itrem0
    static Object c408() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2,3))).subList(0,2)); return l.toArray((Object[]) null); } // unsub.toArraynull
    static Object c409() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2,3))).subList(0,2)); return l.getClass(); } // unsub.class
    static Object c410() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2,3))).subList(0,2)); return l.reversed().reversed().getClass(); } // unsub.revrevclass
    static Object c411() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2,3))).subList(0,2)); Collections.sort((List) l); return l; } // unsub.collshuffle
    static Object c412() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2))).reversed()); l.add(0, 1); return 0; } // unrev.addi
    static Object c413() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2))).reversed()); return l.addAll(Arrays.asList(1)); } // unrev.addAll
    static Object c414() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2))).reversed()); return l.removeAll(Arrays.asList(1)); } // unrev.removeAll
    static Object c415() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2))).reversed()); return l.lastIndexOf(null); } // unrev.lastIndexOf
    static Object c416() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2))).reversed()); l.addLast(1); return 0; } // unrev.addLast
    static Object c417() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2))).reversed()); return l.listIterator(-1); } // unrev.li-
    static Object c418() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2))).reversed()); var i = l.listIterator(); i.next(); i.remove(); return 0; } // unrev.lirem
    static Object c419() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2))).reversed()); return l.toArray(new String[9]); } // unrev.toArrayS9
    static Object c420() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2))).reversed()); return l.listIterator().getClass(); } // unrev.liclass
    static Object c421() { List<Object> l = L.<Object>w(Collections.unmodifiableList(new ArrayList<>(Arrays.asList(1,2))).reversed()); return l instanceof RandomAccess; } // unrev.ra
    static Object c422() { List<Object> l = L.<Object>w(new ArrayList<>(Arrays.asList(1,2)).reversed()); return l.get(-1); } // alrev.get-
    static Object c423() { List<Object> l = L.<Object>w(new ArrayList<>(Arrays.asList(1,2)).reversed()); return l.remove(0); } // alrev.remove
    static Object c424() { List<Object> l = L.<Object>w(new ArrayList<>(Arrays.asList(1,2)).reversed()); return l.addAll(0, Arrays.asList(1)); } // alrev.addAlli
    static Object c425() { List<Object> l = L.<Object>w(new ArrayList<>(Arrays.asList(1,2)).reversed()); return l.retainAll(Arrays.asList(9)); } // alrev.retainAll
    static Object c426() { List<Object> l = L.<Object>w(new ArrayList<>(Arrays.asList(1,2)).reversed()); return l.subList(1, 0); } // alrev.sub1
    static Object c427() { List<Object> l = L.<Object>w(new ArrayList<>(Arrays.asList(1,2)).reversed()); return l.removeLast(); } // alrev.removeLast
    static Object c428() { List<Object> l = L.<Object>w(new ArrayList<>(Arrays.asList(1,2)).reversed()); var i = l.listIterator(l.size()); return i.next(); } // alrev.lnext
    static Object c429() { List<Object> l = L.<Object>w(new ArrayList<>(Arrays.asList(1,2)).reversed()); var i = l.listIterator(); i.set(1); return 0; } // alrev.liset0
    static Object c430() { List<Object> l = L.<Object>w(new ArrayList<>(Arrays.asList(1,2)).reversed()); return l.reversed().getLast(); } // alrev.revlast
    static Object c431() { List<Object> l = L.<Object>w(new ArrayList<>(Arrays.asList(1,2)).reversed()); return l.subList(0, 0).subList(0, 0).getClass(); } // alrev.subsub
    static Object c432() { List<Object> l = L.<Object>w(new ArrayList<>(Arrays.asList(1,2)).reversed()); return l.hashCode(); } // alrev.hash
    static Object c433() { List<Object> l = L.<Object>w(new AL<>()); return l.set(9, 1); } // my.set9
    static Object c434() { List<Object> l = L.<Object>w(new AL<>()); return l.remove((Object) 1); } // my.removeO
    static Object c435() { List<Object> l = L.<Object>w(new AL<>()); return l.addAll(null); } // my.addAllnull
    static Object c436() { List<Object> l = L.<Object>w(new AL<>()); return l.contains(null); } // my.contains
    static Object c437() { List<Object> l = L.<Object>w(new AL<>()); return l.subList(-1, 0); } // my.sub3
    static Object c438() { List<Object> l = L.<Object>w(new AL<>()); return l.getLast(); } // my.getLast
    static Object c439() { List<Object> l = L.<Object>w(new AL<>()); return l.toArray((Object[]) null); } // my.toArraynull
    static Object c440() { List<Object> l = L.<Object>w(new AL<>()); return l.getClass(); } // my.class
    static Object c441() { List<Object> l = L.<Object>w(new AL<>()); return l.reversed().reversed().getClass(); } // my.revrevclass
    static Object c442() { List<Object> l = L.<Object>w(new AL<>()); Collections.sort((List) l); return l; } // my.collshuffle
    static Object c443() { List<Object> l = L.<Object>w(new AL<>().reversed()); l.add(0, 1); return 0; } // myrev.addi
    static Object c444() { List<Object> l = L.<Object>w(new AL<>().reversed()); return l.addAll(Arrays.asList(1)); } // myrev.addAll
    static Object c445() { List<Object> l = L.<Object>w(new AL<>().reversed()); return l.removeAll(Arrays.asList(1)); } // myrev.removeAll
    static Object c446() { List<Object> l = L.<Object>w(new AL<>().reversed()); return l.lastIndexOf(null); } // myrev.lastIndexOf
    static Object c447() { List<Object> l = L.<Object>w(new AL<>().reversed()); l.addLast(1); return 0; } // myrev.addLast
    static Object c448() { List<Object> l = L.<Object>w(new AL<>().reversed()); return l.listIterator(-1); } // myrev.li-
    static Object c449() { List<Object> l = L.<Object>w(new AL<>().reversed()); return l.toArray(new String[9]); } // myrev.toArrayS9
    static Object c450() { List<Object> l = L.<Object>w(new AL<>().reversed()); return l.listIterator().getClass(); } // myrev.liclass
    static Object c451() { List<Object> l = L.<Object>w(new AL<>().reversed()); return l instanceof RandomAccess; } // myrev.ra
    static Object c452() { List<Object> l = L.<Object>w(new ArrayList<>(Arrays.asList(1,2,3)).reversed().subList(0,2)); return l.get(-1); } // alrevsub.get-
    static Object c453() { List<Object> l = L.<Object>w(new ArrayList<>(Arrays.asList(1,2,3)).reversed().subList(0,2)); return l.remove(0); } // alrevsub.remove
    static Object c454() { List<Object> l = L.<Object>w(new ArrayList<>(Arrays.asList(1,2,3)).reversed().subList(0,2)); return l.addAll(0, Arrays.asList(1)); } // alrevsub.addAlli
    static Object c455() { List<Object> l = L.<Object>w(new ArrayList<>(Arrays.asList(1,2,3)).reversed().subList(0,2)); return l.retainAll(Arrays.asList(9)); } // alrevsub.retainAll
    static Object c456() { List<Object> l = L.<Object>w(new ArrayList<>(Arrays.asList(1,2,3)).reversed().subList(0,2)); return l.subList(1, 0); } // alrevsub.sub1
    static Object c457() { List<Object> l = L.<Object>w(new ArrayList<>(Arrays.asList(1,2,3)).reversed().subList(0,2)); return l.removeLast(); } // alrevsub.removeLast
    static Object c458() { List<Object> l = L.<Object>w(new ArrayList<>(Arrays.asList(1,2,3)).reversed().subList(0,2)); var i = l.listIterator(l.size()); return i.next(); } // alrevsub.lnext
    static Object c459() { List<Object> l = L.<Object>w(new ArrayList<>(Arrays.asList(1,2,3)).reversed().subList(0,2)); var i = l.listIterator(); i.set(1); return 0; } // alrevsub.liset0
    static Object c460() { List<Object> l = L.<Object>w(new ArrayList<>(Arrays.asList(1,2,3)).reversed().subList(0,2)); return l.reversed().getLast(); } // alrevsub.revlast
    static Object c461() { List<Object> l = L.<Object>w(new ArrayList<>(Arrays.asList(1,2,3)).reversed().subList(0,2)); return l.subList(0, 0).subList(0, 0).getClass(); } // alrevsub.subsub
    static Object c462() { List<Object> l = L.<Object>w(new ArrayList<>(Arrays.asList(1,2,3)).reversed().subList(0,2)); return l.hashCode(); } // alrevsub.hash
    static Object c463() { int[] a = {3,1,2}; return Arrays.copyOfRange(a, 2, 1); } // arr.int.range1
    static Object c464() { int[] a = null; Arrays.fill(a, (int) 3); return 0; } // arr.int.fillnull
    static Object c465() { int[] a = null; return Arrays.hashCode(a); } // arr.int.hash
    static Object c466() { int[] a = {3,1,2}; Arrays.sort(a, 0, 4); return 0; } // arr.int.sort3
    static Object c467() { long[] a = {3,1,2}; return Arrays.copyOf(a, -1); } // arr.long.copyOf-
    static Object c468() { long[] a = {3,1,2}; return Arrays.copyOfRange(a, -1, 5); } // arr.long.range4
    static Object c469() { long[] a = {3,1,2}; Arrays.fill(a, -1, 1, (long) 3); return 0; } // arr.long.fill2
    static Object c470() { long[] a = null; Arrays.sort(a, 0, 1); return 0; } // arr.long.sortnullr
    static Object c471() { long[] a = {3,1,2}; return Arrays.binarySearch(a, -1, 1, (long) 3); } // arr.long.bs2
    static Object c472() { double[] a = {3,1,2}; return Arrays.copyOfRange(a, 2, 1); } // arr.double.range1
    static Object c473() { double[] a = null; Arrays.fill(a, (double) 3); return 0; } // arr.double.fillnull
    static Object c474() { double[] a = null; return Arrays.hashCode(a); } // arr.double.hash
    static Object c475() { double[] a = {3,1,2}; Arrays.sort(a, 0, 4); return 0; } // arr.double.sort3
    static Object c476() { char[] a = {'c','a','b'}; return Arrays.copyOf(a, -1); } // arr.char.copyOf-
    static Object c477() { char[] a = {'c','a','b'}; return Arrays.copyOfRange(a, -1, 5); } // arr.char.range4
    static Object c478() { char[] a = {'c','a','b'}; Arrays.fill(a, -1, 1, 'c'); return 0; } // arr.char.fill2
    static Object c479() { char[] a = null; Arrays.sort(a, 0, 1); return 0; } // arr.char.sortnullr
    static Object c480() { char[] a = {'c','a','b'}; return Arrays.binarySearch(a, -1, 1, 'c'); } // arr.char.bs2
    static Object c481() { byte[] a = {3,1,2}; return Arrays.copyOfRange(a, 2, 1); } // arr.byte.range1
    static Object c482() { byte[] a = null; Arrays.fill(a, (byte) 3); return 0; } // arr.byte.fillnull
    static Object c483() { byte[] a = null; return Arrays.hashCode(a); } // arr.byte.hash
    static Object c484() { byte[] a = {3,1,2}; Arrays.sort(a, 0, 4); return 0; } // arr.byte.sort3
    static Object c485() { short[] a = {3,1,2}; return Arrays.copyOf(a, -1); } // arr.short.copyOf-
    static Object c486() { short[] a = {3,1,2}; return Arrays.copyOfRange(a, -1, 5); } // arr.short.range4
    static Object c487() { short[] a = {3,1,2}; Arrays.fill(a, -1, 1, (short) 3); return 0; } // arr.short.fill2
    static Object c488() { short[] a = null; Arrays.sort(a, 0, 1); return 0; } // arr.short.sortnullr
    static Object c489() { short[] a = {3,1,2}; return Arrays.binarySearch(a, -1, 1, (short) 3); } // arr.short.bs2
    static Object c490() { float[] a = {3,1,2}; return Arrays.copyOfRange(a, 2, 1); } // arr.float.range1
    static Object c491() { float[] a = null; Arrays.fill(a, (float) 3); return 0; } // arr.float.fillnull
    static Object c492() { float[] a = null; return Arrays.hashCode(a); } // arr.float.hash
    static Object c493() { float[] a = {3,1,2}; Arrays.sort(a, 0, 4); return 0; } // arr.float.sort3
    static Object c494() { boolean[] a = {true,false,true}; return Arrays.copyOf(a, -1); } // arr.boolean.copyOf-
    static Object c495() { boolean[] a = {true,false,true}; return Arrays.copyOfRange(a, -1, 5); } // arr.boolean.range4
    static Object c496() { boolean[] a = {true,false,true}; Arrays.fill(a, -1, 1, true); return 0; } // arr.boolean.fill2
    static Object c497() { Object[] a = null; return Arrays.copyOf(a, 1); } // arr.Object.copyOfnull
    static Object c498() { Object[] a = {3,1,2}; return Arrays.toString(Arrays.copyOfRange(a, 1, 5)); } // arr.Object.range5
    static Object c499() { Object[] a = {3,1,2}; Arrays.fill(a, 0, 4, 3); return 0; } // arr.Object.fill3
    static Object c500() { Object[] a = {3,1,2}; Arrays.sort(a, 2, 1); return 0; } // arr.Object.sort1
    static Object c501() { Object[] a = {3,1,2}; return Arrays.binarySearch(a, 0, 4, 3); } // arr.Object.bs3
    static Object c502() { String[] a = {"c","a","b"}; return Arrays.copyOfRange(a, 4, 5); } // arr.String.range2
    static Object c503() { String[] a = null; Arrays.fill(a, 0, 1, "c"); return 0; } // arr.String.fillnullr
    static Object c504() { String[] a = {"c","a","b"}; return Arrays.hashCode(a); } // arr.String.hash2
    static Object c505() { String[] a = null; return Arrays.binarySearch(a, "c"); } // arr.String.bsnull
    static Object c506() { Object[] a = new String[2]; Arrays.fill(a, 1); return 0; } // x.fillstore
    static Object c507() { Object[] a = {new Object(),new Object()}; Arrays.sort(a); return 0; } // x.sortnocmp
    static Object c508() { Object[] a = {1,2}; Arrays.sort(a, 1, 0, null); return 0; } // x.sortCr1
    static Object c509() { Object[] a = {1,null}; Arrays.sort(a, Collections.reverseOrder()); return 0; } // x.sortrevnull
    static Object c510() { Object[] a = {1,2,3}; return Arrays.binarySearch(a, 2, 1, 3, Collections.reverseOrder()); } // x.bsCr
    static Object c511() { Object[] a = {1, null, new int[]{1}, new String[]{"x"}, null}; a[4] = a; return Arrays.deepToString(a); } // x.deepself
    static Object c512() { return Objects.requireNonNullElse(null, 1); } // x.requireElse2
    static Object c513() { return Objects.checkFromIndexSize(3L, 3L, 5L); } // x.checkFromSizeL
    static Object c514() { return Collections.nCopies(0, 1); } // x.ncopies0
    static Object c515() { return Collections.max(Arrays.asList(null, 1)); } // x.maxnull0
    static Object c516() { return Collections.min((Collection<Integer>) null, Collections.reverseOrder()); } // x.minnullcC
    static Object c517() { Collections.swap(new ArrayList<>(Arrays.asList(1,2)), 0, 2); return 0; } // x.swapA
    static Object c518() { Collections.rotate(null, 1); return 0; } // x.rotaten
    static Object c519() { return Collections.frequency(null, 1); } // x.freqn
    static Object c520() { return Collections.disjoint(new ArrayList<>(Arrays.asList(1)), null); } // x.disjn3
    static Object c521() { return Collections.lastIndexOfSubList(List.of(), null); } // x.lastSubn2
    static Object c522() { var c = new ArrayList<Object>(Arrays.asList(1)); return Collections.unmodifiableCollection(c).equals(c); } // x.unceq
    static Object c523() { return Comparator.naturalOrder().getClass(); } // x.nat
    static Object c524() { Comparator<Integer> x = new Cx(); return x.reversed().getClass(); } // x.rev2class
    static Object c525() { return Comparator.<Integer>reverseOrder().compare(1, null); } // x.revnull2
    static Object c526() { return Comparator.nullsLast(new Cx()).reversed().getClass(); } // x.nullsRevrev
    static Object c527() { new AS<Object>().add(-1, 1); return 0; } // x.aseqaddneg
    static Object c528() { Collections.emptyListIterator().add(null); return 0; } // x.emptyLIadd
}
