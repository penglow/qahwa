import java.lang.annotation.*;

@Target(ElementType.METHOD)
@interface OnlyMethod {
}

@OnlyMethod
class BadTarget {
}
