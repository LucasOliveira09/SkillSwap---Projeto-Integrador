package com.skillswap.api.domain.patrocinio;

public enum StatusPatrocinio {
    /** Pedido feito pelo profissional; o destaque começa quando a equipe confirma o pagamento. */
    AGUARDANDO_PAGAMENTO,
    ATIVO,
    RECUSADO,
    CANCELADO
}
