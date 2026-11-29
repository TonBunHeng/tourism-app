package com.example.smarttourismapp.data.remote.response;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class BusinessPayoutsDto {

    @SerializedName("next_payout_amount")
    private double nextPayoutAmount;

    @SerializedName("next_payout_date")
    private String nextPayoutDate;

    @SerializedName("currency")
    private String currency;

    @SerializedName("settlement_account")
    private SettlementAccountDto settlementAccount;

    @SerializedName("recent_settlements")
    private List<SettlementItemDto> recentSettlements;

    @SerializedName("payouts")
    private List<SettlementItemDto> payouts;

    public BusinessPayoutsDto() {
    }

    public BusinessPayoutsDto(
            double nextPayoutAmount,
            String nextPayoutDate,
            String currency,
            SettlementAccountDto settlementAccount,
            List<SettlementItemDto> recentSettlements
    ) {
        this.nextPayoutAmount = nextPayoutAmount;
        this.nextPayoutDate = nextPayoutDate;
        this.currency = currency;
        this.settlementAccount = settlementAccount;
        this.recentSettlements = recentSettlements;
    }

    public double getNextPayoutAmount() {
        return nextPayoutAmount;
    }

    public String getNextPayoutDate() {
        return nextPayoutDate;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public SettlementAccountDto getSettlementAccount() {
        return settlementAccount;
    }

    public List<SettlementItemDto> getRecentSettlements() {
        return recentSettlements != null ? recentSettlements : payouts;
    }

    public static class SettlementAccountDto {
        @SerializedName("bank_name")
        private String bankName;

        @SerializedName("account_mask")
        private String accountMask;

        @SerializedName("payment_methods")
        private String paymentMethods;

        @SerializedName("verified")
        private boolean verified;

        public SettlementAccountDto() {
        }

        public SettlementAccountDto(String bankName, String accountMask, String paymentMethods, boolean verified) {
            this.bankName = bankName;
            this.accountMask = accountMask;
            this.paymentMethods = paymentMethods;
            this.verified = verified;
        }

        public String getBankName() {
            return bankName;
        }

        public String getAccountMask() {
            return accountMask;
        }

        public String getPaymentMethods() {
            return paymentMethods;
        }

        public boolean isVerified() {
            return verified;
        }
    }

    public static class SettlementItemDto {
        @SerializedName("id")
        private long id;

        @SerializedName("title")
        private String title;

        @SerializedName("settled_at")
        private String settledAt;

        @SerializedName("account_label")
        private String accountLabel;

        @SerializedName("amount")
        private double amount;

        @SerializedName("currency")
        private String currency;

        @SerializedName("status")
        private String status;

        public SettlementItemDto() {
        }

        public SettlementItemDto(
                long id,
                String title,
                String settledAt,
                String accountLabel,
                double amount,
                String currency,
                String status
        ) {
            this.id = id;
            this.title = title;
            this.settledAt = settledAt;
            this.accountLabel = accountLabel;
            this.amount = amount;
            this.currency = currency;
            this.status = status;
        }

        public long getId() {
            return id;
        }

        public String getTitle() {
            return title;
        }

        public String getSettledAt() {
            return settledAt;
        }

        public String getAccountLabel() {
            return accountLabel;
        }

        public double getAmount() {
            return amount;
        }

        public String getCurrency() {
            return currency;
        }

        public String getStatus() {
            return status;
        }
    }
}
