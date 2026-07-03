package com.bank.controller;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import com.bank.util.DBConnection;

@WebServlet("/TransactionServlet")
public class TransactionServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    // Fetch and return the active user data as JSON string literal
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("username") == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        String username = (String) session.getAttribute("username");
        response.setContentType("application/json");
        
        try (Connection conn = DBConnection.getConnection()) {
            String sql = "SELECT account_number, balance FROM users WHERE username = ?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();
            
            if (rs.next()) {
                String jsonResponse = String.format(
                    "{\"username\":\"%s\",\"accountNum\":\"%s\",\"balance\":%.2f}",
                    username, rs.getString("account_number"), rs.getDouble("balance")
                );
                response.getWriter().write(jsonResponse);
            }
        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(500);
        }
    }

    // Process transactional deposits and withdrawals
    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("username") == null) {
            response.sendRedirect("index.html");
            return;
        }

        String username = (String) session.getAttribute("username");
        String action = request.getParameter("action");
        double amount = Double.parseDouble(request.getParameter("amount"));

        try (Connection conn = DBConnection.getConnection()) {
            // Read account information
            String checkSql = "SELECT balance FROM users WHERE username = ?";
            PreparedStatement checkPs = conn.prepareStatement(checkSql);
            checkPs.setString(1, username);
            ResultSet rs = checkPs.executeQuery();
            
            if (rs.next()) {
                double balance = rs.getDouble("balance");

                if ("deposit".equals(action)) {
                    balance += amount;
                } else if ("withdraw".equals(action)) {
                    if (balance < amount) {
                        response.sendRedirect("dashboard.html?status=insufficient");
                        return;
                    }
                    balance -= amount;
                }

                // Update the user details
                String updateSql = "UPDATE users SET balance = ? WHERE username = ?";
                PreparedStatement updatePs = conn.prepareStatement(updateSql);
                updatePs.setDouble(1, balance);
                updatePs.setString(2, username);
                updatePs.executeUpdate();

                response.sendRedirect("dashboard.html?status=success");
            }
        } catch (Exception e) {
            e.printStackTrace();
            response.sendRedirect("dashboard.html?status=error");
        }
    }
}
