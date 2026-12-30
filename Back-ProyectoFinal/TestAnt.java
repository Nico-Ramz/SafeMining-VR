import org.springframework.util.AntPathMatcher;
public class TestAnt {
    public static void main(String[] args) {
        AntPathMatcher matcher = new AntPathMatcher();
        System.out.println("Matches? " + matcher.match("/api/v1/admin/security/users/{id}", "/api/v1/admin/security/users/2"));
    }
}
