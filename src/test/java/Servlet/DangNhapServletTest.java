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
import org.mockito.MockMakers;

import DAO.UserDAO;
import Entity.Users;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

public class DangNhapServletTest {

    private static final String TEST_PREFIX = "junit_log_";

    private HttpServletRequest request;
    private HttpServletResponse response;
    private HttpSession session;
    private RequestDispatcher homeDispatcher;
    private RequestDispatcher loginDispatcher;

    private dang_nhap servlet;
    private UserDAO userDAO;
    private String seededUsername;

    @BeforeEach
    void setUp() {
        request = mock(HttpServletRequest.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        response = mock(HttpServletResponse.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        session = mock(HttpSession.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        homeDispatcher = mock(RequestDispatcher.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        loginDispatcher = mock(RequestDispatcher.class, withSettings().mockMaker(MockMakers.SUBCLASS));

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

    @Test
    void doGet_validRequest_forwardsToDangNhapJsp() throws ServletException, IOException {
        when(request.getRequestDispatcher("/User/dang-nhap.jsp")).thenReturn(loginDispatcher);

        servlet.doGet(request, response);

        verify(request).getRequestDispatcher("/User/dang-nhap.jsp");
        verify(loginDispatcher).forward(request, response);
    }

    @Test
    void doPost_validCredentials_authenticatesUserAndForwardsHome() throws ServletException, IOException {
        when(request.getParameter("username")).thenReturn(seededUsername);
        when(request.getParameter("password")).thenReturn("Pass@123");
        when(request.getSession()).thenReturn(session);
        when(request.getRequestDispatcher("//trang-chu.jsp")).thenReturn(homeDispatcher);
        when(request.getRequestDispatcher("/User/dang-nhap.jsp")).thenReturn(loginDispatcher);

        servlet.doPost(request, response);

        verify(session).setAttribute(anyString(), argThat(arg ->
                arg instanceof Users && seededUsername.equals(((Users) arg).getUserName())
        ));
        verify(homeDispatcher).forward(request, response);

        Users dbUser = userDAO.FindByID(seededUsername);
        assertNotNull(dbUser);
        assertEquals("Pass@123", dbUser.getPassword());
        assertEquals("USER", dbUser.getRole());
    }

    @Test
    void doPost_wrongPassword_doesNotAuthenticateAndForwardsToLoginJsp() throws ServletException, IOException {
        when(request.getParameter("username")).thenReturn(seededUsername);
        when(request.getParameter("password")).thenReturn("WrongPass!999");
        when(request.getRequestDispatcher("/User/dang-nhap.jsp")).thenReturn(loginDispatcher);

        servlet.doPost(request, response);

        verify(session, never()).setAttribute(anyString(), any(Users.class));
        verify(loginDispatcher).forward(request, response);

        Users dbUser = userDAO.FindByID(seededUsername);
        assertNotNull(dbUser);
        assertEquals("Pass@123", dbUser.getPassword());
    }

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