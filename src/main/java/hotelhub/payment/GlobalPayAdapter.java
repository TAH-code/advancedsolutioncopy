package hotelhub.payment;

import com.thirdparty.GlobalPayGateway;
import hotelhub.model.Money;
import hotelhub.exception.PaymentException;

public final class GlobalPayAdapter implements PaymentGateway {
    private final GlobalPayGateway client;
    private final String apiToken;
    public GlobalPayAdapter(GlobalPayGateway client, String apiToken) {
        this.client = client;
        this.apiToken = apiToken;
    }
    @Override public String charge(Money amount, String reference) {
        try { return client.charge(apiToken, amount.amount(), "USD", reference); }
        catch (GlobalPayGateway.GlobalPayException e) {
            throw new PaymentException("GlobalPay declined: " + e.getMessage() + " (limit 3000.00 USD).");
        }
    }
    @Override public void refund(String transactionId, Money amount) {
        try { client.refund(apiToken, transactionId, amount.amount()); }
        catch (GlobalPayGateway.GlobalPayException e) {
            throw new PaymentException("GlobalPay refund failed: " + e.getMessage());
        }
    }
    @Override public String name() { return "GlobalPay"; }
}
