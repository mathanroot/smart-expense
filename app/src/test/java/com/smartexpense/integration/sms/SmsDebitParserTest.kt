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
}
