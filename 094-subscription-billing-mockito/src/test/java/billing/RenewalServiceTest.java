// 094-RenewalServiceTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the renewal logic with mocks. No real payment, database
// or email is involved.

package billing;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RenewalServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 2, 15);

    @Mock
    private SubscriptionStore store;

    @Mock
    private PaymentGateway gateway;

    @Mock
    private Notifier notifier;

    @Captor
    private ArgumentCaptor<Subscription> saved;

    private RenewalService service;

    @BeforeEach
    void createService() {
        Clock clock = Clock.fixed(TODAY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        service = new RenewalService(store, gateway, notifier, clock);
    }

    private static Subscription due(String id) {
        return Subscription.start(id, id + "@example.com", Plan.MONTHLY, LocalDate.of(2026, 1, 15));
    }

    private void gatewayAnswers(PaymentGateway.Result result) throws Exception {
        when(gateway.charge(anyString(), any(), anyString())).thenReturn(result);
    }

    private Subscription savedSubscription() {
        verify(store).save(saved.capture());
        return saved.getValue();
    }

    @Test
    void successfulPaymentExtendsTheSubscription() throws Exception {

        when(store.findDue(TODAY)).thenReturn(List.of(due("ada")));
        gatewayAnswers(PaymentGateway.Result.PAID);

        assertEquals(new RenewalService.Summary(1, 0, 0, 0), service.renewDueSubscriptions());

        Subscription result = savedSubscription();
        assertEquals(LocalDate.of(2026, 3, 15), result.nextAttempt());
        assertEquals(2, result.paidPeriods());
        verify(gateway).charge("ada", new BigDecimal("9.99"), "ada-2-0");
    }

    @Test
    void declinedPaymentIsRepeatedLater() throws Exception {

        when(store.findDue(TODAY)).thenReturn(List.of(due("ada")));
        gatewayAnswers(PaymentGateway.Result.DECLINED);

        service.renewDueSubscriptions();

        Subscription result = savedSubscription();
        assertEquals(Subscription.Status.PAST_DUE, result.status());
        assertEquals(TODAY.plusDays(1), result.nextAttempt());
        verify(notifier).send(eq("ada@example.com"), contains("2026-02-16"));
    }

    @Test
    void cancelsAfterTheLastRetry() throws Exception {

        Subscription subscription = due("ada").paymentFailed(TODAY).paymentFailed(TODAY).paymentFailed(TODAY);
        when(store.findDue(TODAY)).thenReturn(List.of(subscription));
        gatewayAnswers(PaymentGateway.Result.DECLINED);

        assertEquals(1, service.renewDueSubscriptions().cancelled());
        assertEquals(Subscription.Status.CANCELLED, savedSubscription().status());
    }

    @Test
    void successAfterFailuresResetsTheCounter() throws Exception {

        when(store.findDue(TODAY)).thenReturn(List.of(due("ada").paymentFailed(TODAY)));
        gatewayAnswers(PaymentGateway.Result.PAID);

        service.renewDueSubscriptions();

        Subscription result = savedSubscription();
        assertEquals(0, result.failedAttempts());
        assertEquals(Subscription.Status.ACTIVE, result.status());

        // The late payment does not move the normal billing day.
        assertEquals(LocalDate.of(2026, 3, 15), result.nextAttempt());
    }

    @Test
    void technicalErrorsChangeNothing() throws Exception {

        when(store.findDue(TODAY)).thenReturn(List.of(due("ada")));
        when(gateway.charge(anyString(), any(), anyString()))
                .thenThrow(new PaymentGateway.GatewayException("timeout"));

        assertEquals(1, service.renewDueSubscriptions().postponed());

        verify(store, never()).save(any());
        verifyNoInteractions(notifier);
    }

    @Test
    void repeatedRunsAfterATechnicalErrorUseTheSameKey() throws Exception {

        when(store.findDue(TODAY)).thenReturn(List.of(due("ada")));

        // The first call fails, the second one succeeds.
        when(gateway.charge(anyString(), any(), anyString()))
                .thenThrow(new PaymentGateway.GatewayException("timeout"))
                .thenReturn(PaymentGateway.Result.PAID);

        service.renewDueSubscriptions();
        service.renewDueSubscriptions();

        verify(gateway, times(2)).charge("ada", new BigDecimal("9.99"), "ada-2-0");
    }

    @Test
    void oneProblemDoesNotStopTheOthers() throws Exception {

        when(store.findDue(TODAY)).thenReturn(List.of(due("ada"), due("bob"), due("cem")));
        when(gateway.charge(eq("ada"), any(), anyString())).thenReturn(PaymentGateway.Result.PAID);
        when(gateway.charge(eq("bob"), any(), anyString()))
                .thenThrow(new PaymentGateway.GatewayException("timeout"));
        when(gateway.charge(eq("cem"), any(), anyString())).thenReturn(PaymentGateway.Result.DECLINED);

        assertEquals(new RenewalService.Summary(1, 1, 0, 1), service.renewDueSubscriptions());
        verify(store, times(2)).save(any());
    }

    @Test
    void neverChargesCancelledSubscriptions() {

        when(store.findDue(TODAY)).thenReturn(List.of(due("ada").cancelled()));

        service.renewDueSubscriptions();
        verifyNoInteractions(gateway, notifier);
    }

    @Test
    void savesBeforeSendingTheMessage() throws Exception {

        when(store.findDue(TODAY)).thenReturn(List.of(due("ada")));
        gatewayAnswers(PaymentGateway.Result.PAID);

        service.renewDueSubscriptions();

        InOrder order = inOrder(gateway, store, notifier);
        order.verify(gateway).charge(anyString(), any(), anyString());
        order.verify(store).save(any());
        order.verify(notifier).send(anyString(), anyString());
    }

    @Test
    void customersAreNotInformedWhenSavingFails() throws Exception {

        when(store.findDue(TODAY)).thenReturn(List.of(due("ada")));
        gatewayAnswers(PaymentGateway.Result.PAID);
        doThrow(new IllegalStateException("disk full")).when(store).save(any());

        assertThrows(IllegalStateException.class, service::renewDueSubscriptions);
        verifyNoInteractions(notifier);
    }
}
