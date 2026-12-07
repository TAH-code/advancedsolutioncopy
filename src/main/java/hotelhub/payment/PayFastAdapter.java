package hotelhub.payment;

import java.util.UUID;
import com.thirdparty.PayFastClient;
import hotelhub.model.Money;
import hotelhub.exception.PaymentException;

public final class PayFastAdapter implements PaymentGateway {
    private final PayFastClient client;
    private final String merchantKey;
    public PayFastAdapter(PayFastClient client, String merchantKey) {
        this.client = client;
        this.merchantKey = merchantKey;
    }
    @Override public String charge(Money amount, String reference) {
        check(client.makeTxn(merchantKey, cents(amount), "USD"));
        return "PF-" + reference + "-" + UUID.randomUUID();
    }
    @Override public void refund(String transactionId, Money amount) {
        check(client.reverseTxn(merchantKey, cents(amount)));
    }
    private long cents(Money amount) {
        try { return amount.amount().movePointRight(2).longValueExact(); }
        catch (ArithmeticException e) { throw new PaymentException("PayFast: amount is too large."); }
    }
    private void check(int code) {
        if (code == 451) throw new PaymentException("PayFast declined: amount exceeds the 5000.00 USD limit.");
        if (code != 0) throw new PaymentException("PayFast declined: invalid payment amount.");
    }
    @Override public String name() { return "PayFast"; }
}
