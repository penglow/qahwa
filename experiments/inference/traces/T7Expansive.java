class T7Expansive { interface C<T>{} static class P<T> implements C<P<P<T>>>{} static class Q<T> implements C<Q<Q<T>>>{}
 static void t(boolean b){ var x = b ? new P<String>() : new Q<String>(); } }
