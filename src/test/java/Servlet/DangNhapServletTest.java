package Servlet;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;

import DAO.UserDAO;
import Entity.Users;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

public class DangNhapServletTest {
	
	private static final String TEST_PREFIX = "junit_log_";

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private HttpSession session;

    @Mock
    private RequestDispatcher homeDispatcher;

    @Mock
    private RequestDispatcher loginDispatcher;

    private dang_nhap servlet;
    private UserDAO userDAO;
    private String seededUsername;

    @BeforeEach
    void setUp() {
        servlet = new dang_nhap();
        userDAO = new UserDAO();
        seededUsername = TEST_PREFIX + UUID.randomUUID().toString().substring(0, 8);

        Users user = new Users();
        user.setUserName(seededUsername);
        user.setUserPhone("0901234567");
        user.setEmail(seededUsername + "@test.local");
        user.setPassword("Pass@123");
        user.setRole("USER");
        userDAO.CreateUser(user);
    }

    @AfterEach
    void cleanUpTestData() {
        List<Users> allUsers = userDAO.findAll();
        for (Users u : allUsers) {
            if (u.getUserName() != null && u.getUserName().startsWith(TEST_PREFIX) && u.getUserId() != null) {
                userDAO.DeleteUser(u.getUserId());
            }
        }
    }
    
 // GET /dang_nhap forwards to /User/dang-nhap.jsp
    @Test
    void doGet_validRequest_forwardsToDangNhapJsp() throws ServletException, IOException {
        when(request.getRequestDispatcher("/User/dang-nhap.jsp")).thenReturn(loginDispatcher);

        servlet.doGet(request, response);

        verify(request).getRequestDispatcher("/User/dang-nhap.jsp");
        verify(loginDispatcher).forward(request, response);
    }

    // TC_LOG_01: Valid credentials authenticate user in session and verify DB row remains intact
    @Test
    void doPost_validCredentials_authenticatesUserAndForwardsHome() throws ServletException, IOException {
        when(request.getParameter("username")).thenReturn(seededUsername);
        when(request.getParameter("password")).thenReturn("Pass@123");
        when(request.getSession()).thenReturn(session);
        when(request.getRequestDispatcher("//trang-chu.jsp")).thenReturn(homeDispatcher);
        when(request.getRequestDispatcher("/User/dang-nhap.jsp")).thenReturn(loginDispatcher);

        servlet.doPost(request, response);

        // Verify AuthUtil.setUser stored user in session
        verify(session).setAttribute(anyString(), argThat(arg ->
                arg instanceof Users && seededUsername.equals(((Users) arg).getUserName())
        ));
        verify(homeDispatcher).forward(request, response);

        // Verify DB row was not altered during login
        Users dbUser = userDAO.FindByID(seededUsername);
        assertNotNull(dbUser);
        assertEquals("Pass@123", dbUser.getPassword());
        assertEquals("USER", dbUser.getRole());
    }

    // TC_LOG_02: Wrong password does not authenticate session and returns to login JSP
    @Test
    void doPost_wrongPassword_doesNotAuthenticateAndForwardsToLoginJsp() throws ServletException, IOException {
        when(request.getParameter("username")).thenReturn(seededUsername);
        when(request.getParameter("password")).thenReturn("WrongPass!999");
        when(request.getRequestDispatcher("/User/dang-nhap.jsp")).thenReturn(loginDispatcher);

        servlet.doPost(request, response);

        verify(session, never()).setAttribute(anyString(), any(Users.class));
        verify(loginDispatcher).forward(request, response);

        // Verify DB row remains unchanged
        Users dbUser = userDAO.FindByID(seededUsername);
        assertNotNull(dbUser);
        assertEquals("Pass@123", dbUser.getPassword());
    }

    // TC_LOG_03: Unknown username sets error message and forwards to login JSP
    @Test
    void doPost_unknownUsername_setsErrorAndForwardsToLoginJsp() throws ServletException, IOException {
        String unknown = TEST_PREFIX + "unknown_" + UUID.randomUUID().toString().substring(0, 6);
        when(request.getParameter("username")).thenReturn(unknown);
        when(request.getParameter("password")).thenReturn("Pass@123");
        when(request.getRequestDispatcher("/User/dang-nhap.jsp")).thenReturn(loginDispatcher);

        servlet.doPost(request, response);

        verify(request).setAttribute("error", "Tên đăng nhập hoặc mật khẩu không đúng");
        verify(loginDispatcher).forward(request, response);
        assertNull(userDAO.FindByID(unknown), "Unknown user must not be inserted into DB");
    }

    // TC_LOG_04: User with null password in DB triggers catch block and sets error message
    @Test
    void doPost_userWithNullDbPassword_setsErrorAndForwardsToLoginJsp() throws ServletException, IOException {
        String nullPwUser = TEST_PREFIX + "nullpw_" + UUID.randomUUID().toString().substring(0, 6);
        Users u = new Users();
        u.setUserName(nullPwUser);
        u.setUserPhone("0909998887");
        u.setEmail(nullPwUser + "@test.local");
        u.setPassword(null);
        u.setRole("USER");
        userDAO.CreateUser(u);

        when(request.getParameter("username")).thenReturn(nullPwUser);
        when(request.getParameter("password")).thenReturn("Pass@123");
        when(request.getRequestDispatcher("/User/dang-nhap.jsp")).thenReturn(loginDispatcher);

        servlet.doPost(request, response);

        verify(request).setAttribute("error", "Tên đăng nhập hoặc mật khẩu không đúng");
        verify(loginDispatcher).forward(request, response);
    }

}
