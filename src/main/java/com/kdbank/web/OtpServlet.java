package com.kdbank.web;

import com.kdbank.model.User;
import com.kdbank.service.AuthService.LoginExpiredException;
import com.kdbank.service.BankException;
import com.kdbank.service.OtpChallenge;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Step two of login: the code sent to the customer's phone. */
@WebServlet({"/otp", "/otp/resend"})
public class OtpServlet extends BaseServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        OtpChallenge otp = (OtpChallenge) req.getSession().getAttribute(Sessions.OTP);
        if (otp == null) {
            go(req, res, "/login");
            return;
        }
        if (app().otpSender.demo()) req.setAttribute("demoCode", otp.code());
        view(req, res, "otp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        OtpChallenge otp = (OtpChallenge) req.getSession().getAttribute(Sessions.OTP);
        if (otp == null) {
            go(req, res, "/login");
            return;
        }
        try {
            if (req.getServletPath().equals("/otp/resend")) {
                otp.resend(app().clock);
                app().otpSender.send(app().auth.phoneOf(otp.userId()), otp.code());
                success(req, "A new code is on its way.");
                go(req, res, "/otp");
                return;
            }
            User user = app().auth.checkOtp(otp, req.getParameter("code"), req.getRemoteAddr());
            Sessions.signIn(req, user.id(), user.sessionVersion());
            go(req, res, "/dashboard");
        } catch (LoginExpiredException e) {
            req.getSession().removeAttribute(Sessions.OTP);
            error(req, e.getMessage());
            go(req, res, "/login");
        } catch (BankException e) {
            error(req, e.getMessage());
            go(req, res, "/otp");
        }
    }
}
