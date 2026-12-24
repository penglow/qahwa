// More classes than fit into one byte of the numbers that WebAssembly gives to types, with casts to the last ones.
class ManyTypes {
    static class C0 { int id() { return 0; } }
    static class C1 extends C0 { int v1 = 1; int id() { return v1 + super.id(); } }
    static class C2 extends C1 { int v2 = 2; int id() { return v2 + super.id(); } }
    static class C3 extends C2 { int v3 = 3; int id() { return v3 + super.id(); } }
    static class C4 extends C3 { int v4 = 4; int id() { return v4 + super.id(); } }
    static class C5 extends C0 { int v5 = 5; int id() { return v5 + super.id(); } }
    static class C6 extends C5 { int v6 = 6; int id() { return v6 + super.id(); } }
    static class C7 extends C6 { int v7 = 7; int id() { return v7 + super.id(); } }
    static class C8 extends C7 { int v8 = 8; int id() { return v8 + super.id(); } }
    static class C9 extends C8 { int v9 = 9; int id() { return v9 + super.id(); } }
    static class C10 extends C0 { int v10 = 10; int id() { return v10 + super.id(); } }
    static class C11 extends C10 { int v11 = 11; int id() { return v11 + super.id(); } }
    static class C12 extends C11 { int v12 = 12; int id() { return v12 + super.id(); } }
    static class C13 extends C12 { int v13 = 13; int id() { return v13 + super.id(); } }
    static class C14 extends C13 { int v14 = 14; int id() { return v14 + super.id(); } }
    static class C15 extends C0 { int v15 = 15; int id() { return v15 + super.id(); } }
    static class C16 extends C15 { int v16 = 16; int id() { return v16 + super.id(); } }
    static class C17 extends C16 { int v17 = 17; int id() { return v17 + super.id(); } }
    static class C18 extends C17 { int v18 = 18; int id() { return v18 + super.id(); } }
    static class C19 extends C18 { int v19 = 19; int id() { return v19 + super.id(); } }
    static class C20 extends C0 { int v20 = 20; int id() { return v20 + super.id(); } }
    static class C21 extends C20 { int v21 = 21; int id() { return v21 + super.id(); } }
    static class C22 extends C21 { int v22 = 22; int id() { return v22 + super.id(); } }
    static class C23 extends C22 { int v23 = 23; int id() { return v23 + super.id(); } }
    static class C24 extends C23 { int v24 = 24; int id() { return v24 + super.id(); } }
    static class C25 extends C0 { int v25 = 25; int id() { return v25 + super.id(); } }
    static class C26 extends C25 { int v26 = 26; int id() { return v26 + super.id(); } }
    static class C27 extends C26 { int v27 = 27; int id() { return v27 + super.id(); } }
    static class C28 extends C27 { int v28 = 28; int id() { return v28 + super.id(); } }
    static class C29 extends C28 { int v29 = 29; int id() { return v29 + super.id(); } }
    static class C30 extends C0 { int v30 = 30; int id() { return v30 + super.id(); } }
    static class C31 extends C30 { int v31 = 31; int id() { return v31 + super.id(); } }
    static class C32 extends C31 { int v32 = 32; int id() { return v32 + super.id(); } }
    static class C33 extends C32 { int v33 = 33; int id() { return v33 + super.id(); } }
    static class C34 extends C33 { int v34 = 34; int id() { return v34 + super.id(); } }
    static class C35 extends C0 { int v35 = 35; int id() { return v35 + super.id(); } }
    static class C36 extends C35 { int v36 = 36; int id() { return v36 + super.id(); } }
    static class C37 extends C36 { int v37 = 37; int id() { return v37 + super.id(); } }
    static class C38 extends C37 { int v38 = 38; int id() { return v38 + super.id(); } }
    static class C39 extends C38 { int v39 = 39; int id() { return v39 + super.id(); } }
    static class C40 extends C0 { int v40 = 40; int id() { return v40 + super.id(); } }
    static class C41 extends C40 { int v41 = 41; int id() { return v41 + super.id(); } }
    static class C42 extends C41 { int v42 = 42; int id() { return v42 + super.id(); } }
    static class C43 extends C42 { int v43 = 43; int id() { return v43 + super.id(); } }
    static class C44 extends C43 { int v44 = 44; int id() { return v44 + super.id(); } }
    static class C45 extends C0 { int v45 = 45; int id() { return v45 + super.id(); } }
    static class C46 extends C45 { int v46 = 46; int id() { return v46 + super.id(); } }
    static class C47 extends C46 { int v47 = 47; int id() { return v47 + super.id(); } }
    static class C48 extends C47 { int v48 = 48; int id() { return v48 + super.id(); } }
    static class C49 extends C48 { int v49 = 49; int id() { return v49 + super.id(); } }
    static class C50 extends C0 { int v50 = 50; int id() { return v50 + super.id(); } }
    static class C51 extends C50 { int v51 = 51; int id() { return v51 + super.id(); } }
    static class C52 extends C51 { int v52 = 52; int id() { return v52 + super.id(); } }
    static class C53 extends C52 { int v53 = 53; int id() { return v53 + super.id(); } }
    static class C54 extends C53 { int v54 = 54; int id() { return v54 + super.id(); } }
    static class C55 extends C0 { int v55 = 55; int id() { return v55 + super.id(); } }
    static class C56 extends C55 { int v56 = 56; int id() { return v56 + super.id(); } }
    static class C57 extends C56 { int v57 = 57; int id() { return v57 + super.id(); } }
    static class C58 extends C57 { int v58 = 58; int id() { return v58 + super.id(); } }
    static class C59 extends C58 { int v59 = 59; int id() { return v59 + super.id(); } }
    static class C60 extends C0 { int v60 = 60; int id() { return v60 + super.id(); } }
    static class C61 extends C60 { int v61 = 61; int id() { return v61 + super.id(); } }
    static class C62 extends C61 { int v62 = 62; int id() { return v62 + super.id(); } }
    static class C63 extends C62 { int v63 = 63; int id() { return v63 + super.id(); } }
    static class C64 extends C63 { int v64 = 64; int id() { return v64 + super.id(); } }
    static class C65 extends C0 { int v65 = 65; int id() { return v65 + super.id(); } }
    static class C66 extends C65 { int v66 = 66; int id() { return v66 + super.id(); } }
    static class C67 extends C66 { int v67 = 67; int id() { return v67 + super.id(); } }
    static class C68 extends C67 { int v68 = 68; int id() { return v68 + super.id(); } }
    static class C69 extends C68 { int v69 = 69; int id() { return v69 + super.id(); } }
    static class C70 extends C0 { int v70 = 70; int id() { return v70 + super.id(); } }
    static class C71 extends C70 { int v71 = 71; int id() { return v71 + super.id(); } }
    static class C72 extends C71 { int v72 = 72; int id() { return v72 + super.id(); } }
    static class C73 extends C72 { int v73 = 73; int id() { return v73 + super.id(); } }
    static class C74 extends C73 { int v74 = 74; int id() { return v74 + super.id(); } }
    public static void main(String[] args) {
        C0[] all = {new C0(), new C1(), new C2(), new C3(), new C4(), new C5(), new C6(), new C7(), new C8(), new C9(), new C10(), new C11(), new C12(), new C13(), new C14(), new C15(), new C16(), new C17(), new C18(), new C19(), new C20(), new C21(), new C22(), new C23(), new C24(), new C25(), new C26(), new C27(), new C28(), new C29(), new C30(), new C31(), new C32(), new C33(), new C34(), new C35(), new C36(), new C37(), new C38(), new C39(), new C40(), new C41(), new C42(), new C43(), new C44(), new C45(), new C46(), new C47(), new C48(), new C49(), new C50(), new C51(), new C52(), new C53(), new C54(), new C55(), new C56(), new C57(), new C58(), new C59(), new C60(), new C61(), new C62(), new C63(), new C64(), new C65(), new C66(), new C67(), new C68(), new C69(), new C70(), new C71(), new C72(), new C73(), new C74()};
        int sum = 0;
        for (C0 c : all) sum = sum * 3 + c.id();
        System.out.println(sum);
        System.out.println(((C67) all[67]).v67 + " " + (all[67] instanceof C66) + (all[66] instanceof C67));
        System.out.println(((C68) all[68]).v68 + " " + (all[68] instanceof C67) + (all[67] instanceof C68));
        System.out.println(((C69) all[69]).v69 + " " + (all[69] instanceof C68) + (all[68] instanceof C69));
        System.out.println(((C70) all[70]).v70 + " " + (all[70] instanceof C69) + (all[69] instanceof C70));
        System.out.println(((C71) all[71]).v71 + " " + (all[71] instanceof C70) + (all[70] instanceof C71));
        System.out.println(((C72) all[72]).v72 + " " + (all[72] instanceof C71) + (all[71] instanceof C72));
        System.out.println(((C73) all[73]).v73 + " " + (all[73] instanceof C72) + (all[72] instanceof C73));
        System.out.println(((C74) all[74]).v74 + " " + (all[74] instanceof C73) + (all[73] instanceof C74));
        System.out.println(((C74) all[1]).v74);
    }
}
