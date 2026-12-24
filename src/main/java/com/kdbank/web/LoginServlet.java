package com.kdbank.web;

import com.kdbank.model.User;
import com.kdbank.service.BankException;
import com.kdbank.service.OtpChallenge;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Step one of login: username or mobile number, and password. */
@WebServlet("/login")
public class LoginServlet extends BaseServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        if (user(req) != null) go(req, res, "/dashboard");
        else view(req, res, "login");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        try {
            User user = app().auth.checkPassword(req.getParameter("login"), req.getParameter("password"),
                    req.getRemoteAddr());
            OtpChallenge otp = new OtpChallenge(user.id(), app().clock);
            app().otpSender.send(user.phone(), otp.code());
            req.getSession().setAttribute(Sessions.OTP, otp);
            go(req, res, "/otp");
        } catch (BankException e) {
            req.setAttribute("error", e.getMessage());
            view(req, res, "login");
        }
    }
}
