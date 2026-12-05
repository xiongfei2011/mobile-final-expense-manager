# Email reminders: Google Apps Script

The app has no mail server. When "Email reminders" is on in Settings, the 08:00 payment reminder is
also posted to a small Google Apps Script web app, which mails it to the signed-in account's own
verified address. Mail is sent from the Google account that deploys the script; a free account can
send about 100 mails a day.

## Set up (once)

1. Sign in to <https://script.google.com> with the Google account that should send the mail
   (a separate one for the project is best) and create a **New project**.
2. Replace the editor's code with [`Code.gs`](Code.gs).
3. In the Firebase Console open **Project settings > General**, copy the **Web API key** and paste it
   into `FIREBASE_API_KEY`.
4. Choose `testSend` and press **Run**. Google asks for permission to send mail and to connect to
   an external service; allow it. A test mail arrives in that account's inbox.
5. **Deploy > New deployment > Web app**: *Execute as* **Me**, *Who has access* **Anyone**. Copy the
   URL that ends in `/exec`.
6. Paste that URL into `SCRIPT_URL` in
   `app/src/main/java/com/example/expensemanager/ui/reminder/EmailReminder.java` and rebuild.

After you change `Code.gs`, use **Deploy > Manage deployments > Edit > New version** so the same
URL runs the new code.

## Try it

1. Sign in to the app with email and password.
2. Settings > Account: turn on **Email reminders**. The first time, the app sends a verification
   mail; open its link, then turn the switch on again.
3. Press **Send a test email**. It mails the payment reminders due in the next 3 days, or a test
   line when none are due.

## Safety

- The URL is public, but the script only mails the address of a valid Firebase sign-in token, and
  only when that address is verified, so it cannot be used to mail anyone else.
- At most 10 mails per address every 6 hours, 20 lines of 300 characters each, plain text only.
- To stop it, **Deploy > Manage deployments > Archive**.
