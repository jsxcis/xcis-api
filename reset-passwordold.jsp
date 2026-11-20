<%-- reset-password.jsp — place in webapp root or wherever your servlet container serves views from --%>
<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>Reset Password</title>
    <style>
        body { font-family: sans-serif; max-width: 400px; margin: 60px auto; }
        input { display: block; width: 100%; padding: 8px; margin: 8px 0 16px; box-sizing: border-box; }
        button { padding: 10px 20px; }
        .message { margin-top: 16px; }
        .error { color: #b00020; }
        .success { color: #0a7a2f; }
    </style>
</head>
<body>
    <h2>Reset your password</h2>
    <form id="resetForm">
        <label for="newPassword">New password</label>
        <input type="password" id="newPassword" minlength="8" required>

        <label for="confirmPassword">Confirm new password</label>
        <input type="password" id="confirmPassword" minlength="8" required>

        <button type="submit">Reset password</button>
    </form>
    <div id="message" class="message"></div>

    <script>
        const params = new URLSearchParams(window.location.search);
        const token = params.get('token');
        const messageEl = document.getElementById('message');

        if (!token) {
            messageEl.textContent = 'This reset link is missing a token.';
            messageEl.className = 'message error';
            document.getElementById('resetForm').style.display = 'none';
        }

        document.getElementById('resetForm').addEventListener('submit', async (e) => {
            e.preventDefault();
            const newPassword = document.getElementById('newPassword').value;
            const confirmPassword = document.getElementById('confirmPassword').value;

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
