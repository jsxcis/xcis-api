package xcispkg;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.PublicKey;
import java.security.Signature;
import java.util.Base64;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Checks the signed note xcis.com.au adds to off-farm requests (header X-Xcis-Cloud-Assertion).
 *
 * Off the farm, the app talks to https://gauge.xcis.com.au/gw/<gatewayID>/...; nginx asks xcis-cloud
 * whether the caller's xcis.com.au login may use this gateway, and if so passes the request here over
 * the VPN with a note naming the user on this gateway the account acts as, signed with the cloud's
 * Ed25519 key. AuthFilter treats a request with a valid note as logged in as that user.
 *
 * A note is accepted only if: it is signed by the key this gateway got when it linked / checked in;
 * it names this gateway; and it is in date (it lasts about two minutes; 60 s of clock difference allowed).
 */
public final class CloudAssertion
{
	public static final String HEADER = "X-Xcis-Cloud-Assertion";
	private static final long SKEW_SECONDS = 60;
	private static final long MAX_LIFETIME_SECONDS = 300;

	/** Who an accepted note says is calling. */
	public record Claims(String user, String email, long accountID) { }

	private CloudAssertion() { }

	/** The note's claims, or null (with the reason in the log) if it isn't valid. */
	public static Claims verify(String note)
	{
		String why = check(note);
		if (why == null) return parsed(note);
		System.out.println("CloudAssertion: off-farm request refused: " + why);
		return null;
	}

	private static String check(String note)
	{
		if (note == null || note.length() > 4096) return "missing or too long";
		String gatewayID = CloudLink.gatewayID();
		PublicKey key = CloudLink.signingKey();
		if (gatewayID == null) return "this gateway isn't linked to xcis.com.au";
		if (key == null) return "no cloud signing key yet (it arrives with the next check-in)";
		int dot = note.indexOf('.');
		if (dot <= 0 || dot != note.lastIndexOf('.')) return "malformed";
		try
		{
			Signature s = Signature.getInstance("Ed25519");
			s.initVerify(key);
			s.update(note.substring(0, dot).getBytes(StandardCharsets.US_ASCII));
			if (!s.verify(Base64.getUrlDecoder().decode(note.substring(dot + 1)))) return "bad signature";
			JSONObject c = claims(note);
			if (c.optInt("v") != 1) return "unknown version";
			if (!gatewayID.equals(c.optString("gw"))) return "for another gateway";
			long now = System.currentTimeMillis() / 1000;
			long iat = c.optLong("iat"), exp = c.optLong("exp");
			if (exp < now - SKEW_SECONDS) return "expired";
			if (iat > now + SKEW_SECONDS || exp - iat > MAX_LIFETIME_SECONDS) return "bad times";
			if (c.optString("user").isBlank()) return "no user";
			return null;
		}
		catch (GeneralSecurityException | IllegalArgumentException | JSONException e)
		{
			return "malformed (" + e.getClass().getSimpleName() + ")";
		}
	}

	private static JSONObject claims(String note)
	{
		String body = note.substring(0, note.indexOf('.'));
		return new JSONObject(new String(Base64.getUrlDecoder().decode(body), StandardCharsets.UTF_8));
	}

	private static Claims parsed(String note)
	{
		JSONObject c = claims(note);
		return new Claims(c.getString("user"), c.optString("email", ""), c.optLong("acct"));
	}
}
