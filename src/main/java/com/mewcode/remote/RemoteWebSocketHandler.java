package com.mewcode.remote;

import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

/**
 * WebSocket 接入层，只负责连接生命周期，业务交给 {@link RemoteServer}。
 */
@Component
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class RemoteWebSocketHandler extends TextWebSocketHandler {

    private final RemoteServer remote;

    public RemoteWebSocketHandler(RemoteServer remote) {
        this.remote = remote;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        remote.onConnect(session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        remote.onClose(session);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        remote.onMessage(message.getPayload());
    }
}
