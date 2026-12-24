package cr.tiquilauncher.client.cosmetics;

import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Servidor de capas y alas (cloudflare/capes). Se le manda el UUID de los jugadores que se ven y, si cambias tus cosméticos, el cambio firmado. */
final class Api {
	/**
	 * El launcher en modo desarrollo puede apuntarlo a un servidor de prueba en la propia máquina con
	 * -Dtiquicapes.api=http://127.0.0.1:PUERTO (solo se acepta localhost).
	 */
	private static final String BASE = base();

	/** Pocos hilos: en un servidor lleno las preguntas hacen fila en vez de salir todas juntas. */
	static final ExecutorService POOL = Executors.newFixedThreadPool(3, r -> {
		Thread t = new Thread(r, "TiquiClient cosméticos");
		t.setDaemon(true);
		return t;
	});

	private static String base() {
		String dev = System.getProperty("tiquicapes.api", "");
		if (dev.matches("http://(127\\.0\\.0\\.1|localhost)(:\\d{1,5})?")) return dev;
		return "https://tiquilauncher-capes.tiquilauncher.workers.dev";
	}

	/** El servidor (o Mojang) contestó que no; el mensaje se le puede mostrar al jugador. */
	static final class Refused extends IOException {
		Refused(String message) {
			super(message);
		}
	}

	private static HttpURLConnection open(String url) throws IOException {
		HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
		c.setConnectTimeout(8000);
		c.setReadTimeout(10000);
		c.setRequestProperty("User-Agent", "TiquiClient/1.1");
		return c;
	}

	private static byte[] read(InputStream stream, int max) throws IOException {
		try (InputStream in = stream) {
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] b = new byte[8192];
			for (int n; in != null && (n = in.read(b)) > 0; ) {
				out.write(b, 0, n);
				if (out.size() > max) throw new IOException("Respuesta demasiado grande");
			}
			return out.toByteArray();
		}
	}

	private static void send(HttpURLConnection c, String method, byte[] body) throws IOException {
		c.setRequestMethod(method);
		c.setDoOutput(true);
		c.setFixedLengthStreamingMode(body.length);
		try (OutputStream out = c.getOutputStream()) {
			out.write(body);
		}
	}

	static byte[] get(String path, int max) throws IOException {
		HttpURLConnection c = open(BASE + path);
		try {
			if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
			return read(c.getInputStream(), max);
		} finally {
			c.disconnect();
		}
	}

	/** Manda un cambio firmado al servidor de TiquiLauncher. */
	static void put(String path, String json) throws IOException {
		HttpURLConnection c = open(BASE + path);
		try {
			c.setRequestProperty("Content-Type", "application/json");
			send(c, "PUT", json.getBytes(StandardCharsets.UTF_8));
			if (c.getResponseCode() == 200) return;
			String why = null;
			try {
				why = new JsonParser().parse(new String(read(c.getErrorStream(), 16 * 1024), StandardCharsets.UTF_8)).getAsJsonObject().get("error").getAsString();
			} catch (RuntimeException ignored) {
				// sin explicación
			}
			throw new Refused(why != null ? why : "El servidor no aceptó el cambio (" + c.getResponseCode() + ").");
		} finally {
			c.disconnect();
		}
	}

	/** Certificado de jugador de la cuenta. El token de la sesión solo viaja a Mojang, a esta dirección fija. */
	static String mojangCertificate(String token) throws IOException {
		HttpURLConnection c = open("https://api.minecraftservices.com/player/certificates");
		c.setInstanceFollowRedirects(false);
		try {
			c.setRequestProperty("Authorization", "Bearer " + token);
			c.setRequestProperty("Content-Type", "application/json");
			send(c, "POST", new byte[0]);
			int code = c.getResponseCode();
			if (code == 401) throw new Refused("Tu sesión venció: cierra el juego y vuelve a abrirlo desde el launcher.");
			if (code != 200) throw new Refused("Mojang no entregó tu certificado de jugador (" + code + ").");
			return new String(read(c.getInputStream(), 64 * 1024), StandardCharsets.UTF_8);
		} finally {
			c.disconnect();
		}
	}

	/** Descarga un PNG y lo devuelve como pixeles ARGB; falla si no mide exactamente w × h. */
	static int[] image(String path, int w, int h, int max) throws IOException {
		BufferedImage img = ImageIO.read(new ByteArrayInputStream(get(path, max)));
		if (img == null || img.getWidth() != w || img.getHeight() != h) throw new IOException("Imagen inválida");
		return img.getRGB(0, 0, w, h, null, 0, w);
	}

	private Api() {
	}
}
