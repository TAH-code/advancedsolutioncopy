package hotelhub.service;

import java.util.Map;
import hotelhub.model.*;
import hotelhub.payment.*;
import hotelhub.exception.ValidationException;

public final class PaymentService {
    private final Map<String, PaymentGateway> gateways;
    private PaymentGateway active;
    public PaymentService(Map<String, PaymentGateway> gateways, String configuredProvider) {
        this.gateways = Map.copyOf(gateways); select(configuredProvider);
    }
    public void select(String provider) {
        PaymentGateway gateway = gateways.get(provider);
        if (gateway == null) throw new ValidationException("Unknown payment provider: " + provider);
        active = gateway;
    }
    public String activeName() { return active.name(); }
    public PaymentReceipt pay(Booking booking) {
        String transaction = active.charge(booking.total(), "BOOKING-" + booking.id());
        return new PaymentReceipt(transaction, active, booking.total());
    }
    public void refund(PaymentReceipt receipt, Money amount) {
        if (amount.isPositive()) receipt.gateway().refund(receipt.transactionId(), amount);
    }
}
