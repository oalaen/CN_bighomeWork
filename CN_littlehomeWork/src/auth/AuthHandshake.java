package auth;

import javax.servlet.http.HttpSession;
import javax.websocket.HandshakeResponse;
import javax.websocket.server.HandshakeRequest;
import javax.websocket.server.ServerEndpointConfig;

/** 把 WebSocket 握手对应的 HTTP Session 交给端点。 */
public class AuthHandshake extends ServerEndpointConfig.Configurator {
    public static final String HTTP_SESSION = "authHttpSession";

    @Override
    public void modifyHandshake(ServerEndpointConfig config, HandshakeRequest request,
                                HandshakeResponse response) {
        Object session = request.getHttpSession();
        if (session instanceof HttpSession) {
            config.getUserProperties().put(HTTP_SESSION, session);
        } else {
            config.getUserProperties().remove(HTTP_SESSION);
        }
    }
}
