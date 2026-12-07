package hotelhub.payment;

import hotelhub.model.Money;

public interface PaymentGateway {
    String charge(Money amount, String reference);
    void refund(String transactionId, Money amount);
    String name();
}
