package com.jyotish.sakha

import android.security.NetworkSecurityPolicy
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NetworkSecurityConfigTest {

    @Test
    fun cleartextTraffic_isPermittedOnlyForLoopbackHosts() {
        val policy = NetworkSecurityPolicy.getInstance()

        assertFalse(
            "Global cleartext traffic must be disabled by default",
            policy.isCleartextTrafficPermitted
        )

        assertTrue(
            "Loopback IPv4 127.0.0.1 should allow cleartext HTTP",
            policy.isCleartextTrafficPermitted("127.0.0.1")
        )
        assertTrue(
            "Loopback hostname localhost should allow cleartext HTTP",
            policy.isCleartextTrafficPermitted("localhost")
        )

        assertFalse(
            "Subdomains of localhost must not allow cleartext HTTP",
            policy.isCleartextTrafficPermitted("sub.localhost")
        )
        assertFalse(
            "LAN hosts must require HTTPS",
            policy.isCleartextTrafficPermitted("192.168.1.10")
        )
        assertFalse(
            "Emulator host alias must not allow cleartext HTTP in default config",
            policy.isCleartextTrafficPermitted("10.0.2.2")
        )
        assertFalse(
            "Remote cloud hosts must require HTTPS",
            policy.isCleartextTrafficPermitted("api.openai.com")
        )
        assertFalse(
            "Arbitrary remote hosts must require HTTPS",
            policy.isCleartextTrafficPermitted("example.com")
        )
    }
}
