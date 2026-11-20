<%-- reset-password.jsp --%>
<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Reset Password</title>
    <style>
        * { box-sizing: border-box; }

        body {
            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
            margin: 0;
            padding: 24px 16px;
            background: #f5f5f5;
        }

        .card {
            max-width: 400px;
            margin: 40px auto;
            background: #fff;
            padding: 24px;
            border-radius: 8px;
            box-shadow: 0 1px 4px rgba(0,0,0,0.1);
        }

        h2 {
            margin-top: 0;
            font-size: 1.3rem;
        }

        label {
            display: block;
            font-size: 0.9rem;
            margin-bottom: 4px;
        }

        input {
            display: block;
            width: 100%;
            padding: 12px;
            margin-bottom: 16px;
            font-size: 16px; /* prevents iOS Safari from auto-zooming on focus */
            border: 1px solid #ccc;
            border-radius: 4px;
        }

        button {
            width: 100%;
            padding: 14px;
            font-size: 16px;
            background: #2563eb;
            color: #fff;
            border: none;
            border-radius: 4px;
            cursor: pointer;
        }

        button:active {
            background: #1e4fd1;
        }

        .message {
            margin-top: 16px;
            font-size: 0.9rem;
        }

        .error { color: #b00020; }
        .success { color: #0a7a2f; }

        @media (max-width: 480px) {
            .card {
                margin: 16px auto;
                padding: 20px;
            }
        }
    </style>
</head>
<body>
    <div class="card">
        <h2>Reset your password</h2>
        <form id="resetForm">
            <label for="newPassword">New password</label>
            <input type="password" id="newPassword" minlength="8" required autocomplete="new-password">

            <label for="confirmPassword">Confirm new password</label>
            <input type="password" id="confirmPassword" minlength="8" required autocomplete="new-password">

            <button type="submit">Reset password</button>
        </form>
        <div id="message" class="message"></div>
    </div>

    <script>
        const params = new URLSearchParams(window.location.search);
        const token = params.get('token');
        const messageEl = document.getElementById('message');
        const PASSWORD_RULE = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,}$/;

        if (!token) {
            messageEl.textContent = 'This reset link is missing a token.';
            messageEl.className = 'message error';
            document.getElementById('resetForm').style.display = 'none';
        }

        document.getElementById('resetForm').addEventListener('submit', async (e) => {
            e.preventDefault();
            const newPassword = document.getElementById('newPassword').value;
            const confirmPassword = document.getElementById('confirmPassword').value;

            if (!PASSWORD_RULE.test(newPassword)) {
            messageEl.textContent = 'Password must be at least 8 characters and include an uppercase letter, a lowercase letter, and a number.';
            messageEl.className = 'message error';
            return;
        }

            if (newPassword !== confirmPassword) {
                messageEl.textContent = 'Passwords do not match.';
                messageEl.className = 'message error';
                return;
            }

            const body = new URLSearchParams();
            body.set('token', token);
            body.set('newPassword', newPassword);

            try {
                const response = await fetch('<%= request.getContextPath() %>/xcisconfirmpasswordresetrest', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                    body: body.toString()
                });

                if (response.ok) {
                    messageEl.textContent = 'Your password has been reset. You can now log in.';
                    messageEl.className = 'message success';
                    document.getElementById('resetForm').style.display = 'none';
                } else {
                    messageEl.textContent = 'This reset link is invalid or has expired. Please request a new one.';
                    messageEl.className = 'message error';
                }
            } catch (err) {
                messageEl.textContent = 'Something went wrong. Please try again.';
                messageEl.className = 'message error';
            }
        });
    </script>
</body>
</html>