/**
 * ExpenseManager reminder mailer (Google Apps Script web app).
 *
 * The app posts {idToken, subject, lines}. The script asks Firebase whose sign-in token it is and
 * mails the lines to that account's own, verified address only, so the public URL cannot be used
 * to mail anyone else. Mail goes out from the Google account that deployed the script.
 * Setup: see README.md next to this file.
 */

// Firebase Console > Project settings > General > Web API key. It is public, like the one in the app.
const FIREBASE_API_KEY = 'PASTE_WEB_API_KEY_HERE';
const MAX_LINES = 20;
const MAX_LINE_LENGTH = 300;
const MAX_MAILS_PER_ADDRESS = 10; // per 6 hours, the longest the script cache keeps a value

function doPost(e) {
  try {
    const body = JSON.parse(e.postData.contents);
    const email = verifiedEmail(String(body.idToken || ''));
    const lines = (Array.isArray(body.lines) ? body.lines : [])
        .slice(0, MAX_LINES)
        .map(function (line) { return String(line).slice(0, MAX_LINE_LENGTH); });
    if (lines.length === 0) {
      return reply({error: 'empty'});
    }
    if (!countMail(email)) {
      return reply({error: 'limit'});
    }
    const subject = '[ExpenseManager] ' + String(body.subject || 'Reminder').slice(0, 120);
    // Plain text only, so nothing the app sends can turn into links or markup.
    MailApp.sendEmail(email, subject, lines.join('\n') + '\n\n-- ExpenseManager');
    return reply({ok: true});
  } catch (err) {
    return reply({error: String(err && err.message ? err.message : err)});
  }
}

/** The account's address, if the token is valid and the address was verified; throws otherwise. */
function verifiedEmail(idToken) {
  if (!idToken) {
    throw new Error('bad_token');
  }
  const response = UrlFetchApp.fetch(
      'https://identitytoolkit.googleapis.com/v1/accounts:lookup?key=' + FIREBASE_API_KEY, {
        method: 'post',
        contentType: 'application/json',
        payload: JSON.stringify({idToken: idToken}),
        muteHttpExceptions: true,
      });
  if (response.getResponseCode() !== 200) {
    throw new Error('bad_token');
  }
  const users = JSON.parse(response.getContentText()).users || [];
  if (users.length === 0 || !users[0].email) {
    throw new Error('no_email');
  }
  // Without this anyone could sign up with someone else's address and mail it through us.
  if (!users[0].emailVerified) {
    throw new Error('email_not_verified');
  }
  return users[0].email;
}

/** Counts one mail for the address; false once it reached the limit. */
function countMail(email) {
  const cache = CacheService.getScriptCache();
  const key = 'sent_' + email;
  const sent = Number(cache.get(key) || 0);
  if (sent >= MAX_MAILS_PER_ADDRESS) {
    return false;
  }
  cache.put(key, String(sent + 1), 21600);
  return true;
}

function reply(result) {
  return ContentService.createTextOutput(JSON.stringify(result))
      .setMimeType(ContentService.MimeType.JSON);
}

/** Run this once from the editor: it asks for the mail permission and mails you a test. */
function testSend() {
  const me = Session.getEffectiveUser().getEmail();
  MailApp.sendEmail(me, '[ExpenseManager] Test', 'The reminder mailer can send mail from ' + me + '.');
  Logger.log('Sent a test mail to ' + me + '. Mail left today: ' + MailApp.getRemainingDailyQuota());
}
