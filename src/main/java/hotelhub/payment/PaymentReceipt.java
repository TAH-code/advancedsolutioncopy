package hotelhub.payment;

import hotelhub.model.Money;

/** Keeps the original gateway even if the manager changes the active provider. */
public record PaymentReceipt(String transactionId, PaymentGateway gateway, Money paid) { }
