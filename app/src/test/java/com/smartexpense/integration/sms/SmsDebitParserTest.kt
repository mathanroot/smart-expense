package com.smartexpense.integration.sms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SmsDebitParserTest {

    @Test
    fun testSbiUpiDebitSms() {
        val sms = "Dear SBI User, your A/c ending 1234 is debited by Rs 350.00 on 02Nov26 by UPI to HPCL Petrol ref no 43210. Avl Bal Rs 5,420.00"
        val parsed = SmsDebitParser.parse(sms)

        assertNotNull(parsed)
        assertEquals(350.0, parsed!!.amount, 0.001)
        assertEquals("UPI", parsed.paymentMethodName)
    }

    @Test
    fun testHdfcCardDebitSms() {
        val sms = "INR 1,250.50 debited from HDFC Bank Card ending 5678 on 02-NOV-26 at Zomato. Avl limit INR 45,000.00"
        val parsed = SmsDebitParser.parse(sms)

        assertNotNull(parsed)
        assertEquals(1250.50, parsed!!.amount, 0.001)
        assertEquals("Debit Card", parsed.paymentMethodName)
    }

    @Test
    fun testPhonePePaidSms() {
        val sms = "Paid Rs.120 to Swiggy via PhonePe UPI. Txn ID: T24110212345."
        val parsed = SmsDebitParser.parse(sms)

        assertNotNull(parsed)
        assertEquals(120.0, parsed!!.amount, 0.001)
        assertEquals("UPI", parsed.paymentMethodName)
    }

    @Test
    fun testCreditSmsIgnored() {
        val sms = "Dear Customer, your A/c ending 1234 has been credited with Rs 25,000.00 on 01Nov26 towards Salary."
        val parsed = SmsDebitParser.parse(sms)

        assertNull("Credit SMS must be ignored so it is not recorded as an expense", parsed)
    }

    @Test
    fun testOtpSmsIgnored() {
        val sms = "Your OTP for login is 482910. Do not share this OTP with anyone."
        val parsed = SmsDebitParser.parse(sms)

        assertNull("OTP SMS must be ignored", parsed)
    }

    @Test
    fun testCreditSmsMentioningDebitedIgnored() {
        val sms = "Rs 500.00 credited to your A/c XX1234 on 18Dec26 as refund for earlier debited txn via UPI."
        val parsed = SmsDebitParser.parse(sms)

        assertNull("Credited/refund SMS must be ignored even if 'debited' appears", parsed)
    }

    @Test
    fun testCrToAccountWithVpaIgnored() {
        val sms = "Rs. 1,000.00 Cr to A/c XX1234 from VPA friend@okicici on 18-12-26."
        val parsed = SmsDebitParser.parse(sms)

        assertNull("Cr to A/c SMS must be ignored", parsed)
    }

    @Test
    fun testCreditCardSpentSmsDetected() {
        val sms = "INR 850.00 spent on your HDFC Credit Card ending 4321 at Amazon on 18-12-26."
        val parsed = SmsDebitParser.parse(sms)

        assertNotNull("Credit Card spend should be detected as an expense", parsed)
        assertEquals(850.0, parsed!!.amount, 0.001)
        assertEquals("Credit Card", parsed.paymentMethodName)
    }

    @Test
    fun testFailedDebitSmsIgnored() {
        val sms = "Your UPI txn of Rs 500.00 debited attempt has failed. Amount will not be deducted."
        val parsed = SmsDebitParser.parse(sms)

        assertNull("Failed transaction SMS must be ignored", parsed)
    }

    @Test
    fun testGooglePayUnder500NotificationDetected() {
        val notif = "Paid ₹150.00 to Tea Shop via Google Pay"
        val parsed = SmsDebitParser.parse(notif)

        assertNotNull(parsed)
        assertEquals(150.0, parsed!!.amount, 0.001)
        assertEquals("UPI", parsed.paymentMethodName)
    }

    @Test
    fun testPaytmUnder500NotificationDetected() {
        val notif = "Payment of ₹45 to Metro Coffee successful"
        val parsed = SmsDebitParser.parse(notif)

        assertNotNull(parsed)
        assertEquals(45.0, parsed!!.amount, 0.001)
        assertEquals("UPI", parsed.paymentMethodName)
    }

    @Test
    fun testIncomingPaidYouNotificationIgnored() {
        val notif = "Ramesh paid you ₹150.00 on Google Pay"
        val parsed = SmsDebitParser.parse(notif)

        assertNull("Incoming 'paid you' notification must be ignored", parsed)
    }

    @Test
    fun testPromoScratchCardNotificationIgnored() {
        val notif = "Win up to ₹500 cashback on your next UPI payment!"
        val parsed = SmsDebitParser.parse(notif)

        assertNull("Promotional notification must be ignored", parsed)
    }

    @Test
    fun testSbiDebitAndCreditedToVpaDetected() {
        val sms = "Dear SBI User, your A/c X1234-debited by Rs 500.00 on 23Dec26 and credited to VPA hpcl@okaxis Ref No 123456."
        val parsed = SmsDebitParser.parse(sms)

        assertNotNull("Debit SMS mentioning 'credited to VPA' must still be detected", parsed)
        assertEquals(500.0, parsed!!.amount, 0.001)
        assertEquals("UPI", parsed.paymentMethodName)
    }

    @Test
    fun testDebitedFromMyAccountAndCreditedToOtherAccountDetected() {
        val sms = "Dear Customer, Rs 1,200.00 has been debited from A/c XX1234 and credited to A/c XX9999 via IMPS."
        val parsed = SmsDebitParser.parse(sms)

        assertNotNull("Outgoing transfer 'debited from A/c ... credited to A/c ...' must be detected", parsed)
        assertEquals(1200.0, parsed!!.amount, 0.001)
        assertEquals("Bank Transfer", parsed.paymentMethodName)
    }

    @Test
    fun testVpaIsCreditedAfterDebitDetected() {
        val sms = "Your A/c XX1234 is debited for Rs 250.00 on 30-12-26; VPA shop@okicici is credited."
        val parsed = SmsDebitParser.parse(sms)

        assertNotNull("Debit SMS where receiver VPA 'is credited' must be detected", parsed)
        assertEquals(250.0, parsed!!.amount, 0.001)
        assertEquals("UPI", parsed.paymentMethodName)
    }
}
