package com.dnfapps.arrmatey.arr.api.client

import java.security.cert.CertificateException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class TlsEngineConfigTest {
    @Test
    fun parseSingleCertificateExtractsSubjectSansIssuerAndDates() {
        val certs = parsePemCertificates(SELF_SIGNED_PEM)
        assertEquals(1, certs.size)
        val cert = certs.first()
        assertEquals("radarr.local", cert.commonName)
        assertEquals("radarr.local", cert.issuer)
        assertEquals(listOf("radarr.local", "10.0.0.10"), cert.subjectAlternativeNames)
        assertEquals("2095-05-15", cert.notAfter)
    }

    @Test
    fun parseChainPemExtractsAllCertificatesIncludingCommentsAndCrlf() {
        val chainPem = buildString {
            appendLine("Bag Attributes")
            appendLine("    friendlyName: sonarr")
            append(LEAF_PEM.replace("\n", "\r\n"))
            append("\r\n\r\n")
            append("# Intermediate CA\r\n")
            append(INTERMEDIATE_PEM.replace("\n", "\r\n"))
            append("\r\n")
            append(ROOT_PEM)
        }

        val certs = parsePemCertificates(chainPem)
        assertEquals(3, certs.size)

        val leaf = certs[0]
        assertEquals("sonarr.home.arpa", leaf.commonName)
        assertEquals("Home Lab Intermediate CA", leaf.issuer)
        assertEquals(listOf("sonarr.home.arpa", "*.home.arpa", "192.168.1.50"), leaf.subjectAlternativeNames)
        assertFalse(leaf.isCa)

        val intermediate = certs[1]
        assertEquals("Home Lab Intermediate CA", intermediate.commonName)
        assertEquals("Home Lab Root CA", intermediate.issuer)
        assertTrue(intermediate.isCa)

        val root = certs[2]
        assertEquals("Home Lab Root CA", root.commonName)
        assertEquals("Home Lab Root CA", root.issuer)
        assertTrue(root.isCa)
    }

    @Test
    fun parseInvalidPemReturnsEmptyList() {
        assertTrue(parsePemCertificates("").isEmpty())
        assertTrue(parsePemCertificates("not a certificate").isEmpty())
        assertTrue(
            parsePemCertificates("-----BEGIN CERTIFICATE-----\nINVALID\n-----END CERTIFICATE-----").isEmpty(),
        )
    }

    @Test
    fun customCaTrustManagerAcceptsChainPemAgainstFullServerChain() {
        val chainPem = "$LEAF_PEM\n$INTERMEDIATE_PEM\n$ROOT_PEM"
        val pair = createCustomCaTrustManager(chainPem)
        assertNotNull(pair)

        val leafCert = parseX509Certificates(LEAF_PEM).single()
        val interCert = parseX509Certificates(INTERMEDIATE_PEM).single()

        // Server sends [leaf, intermediate]
        pair.second.checkServerTrusted(arrayOf(leafCert, interCert), "RSA")
    }

    @Test
    fun customCaTrustManagerAcceptsChainPemAgainstLeafOnlyServerResponse() {
        val chainPem = "$LEAF_PEM\n$INTERMEDIATE_PEM\n$ROOT_PEM"
        val pair = createCustomCaTrustManager(chainPem)
        assertNotNull(pair)

        val leafCert = parseX509Certificates(LEAF_PEM).single()

        // Server sends only [leaf]
        pair.second.checkServerTrusted(arrayOf(leafCert), "RSA")
    }

    @Test
    fun customCaTrustManagerAcceptsRootCaPemAgainstLeafAndIntermediate() {
        val pair = createCustomCaTrustManager(ROOT_PEM)
        assertNotNull(pair)

        val leafCert = parseX509Certificates(LEAF_PEM).single()
        val interCert = parseX509Certificates(INTERMEDIATE_PEM).single()

        pair.second.checkServerTrusted(arrayOf(leafCert, interCert), "RSA")
    }

    @Test
    fun customCaTrustManagerAcceptsPinnedNonSelfSignedLeafCert() {
        val pair = createCustomCaTrustManager(LEAF_PEM)
        assertNotNull(pair)

        val leafCert = parseX509Certificates(LEAF_PEM).single()
        pair.second.checkServerTrusted(arrayOf(leafCert), "RSA")
    }

    @Test
    fun customCaTrustManagerAcceptsStandaloneSelfSignedCert() {
        val pair = createCustomCaTrustManager(SELF_SIGNED_PEM)
        assertNotNull(pair)

        val selfCert = parseX509Certificates(SELF_SIGNED_PEM).single()
        pair.second.checkServerTrusted(arrayOf(selfCert), "RSA")
    }

    @Test
    fun customCaTrustManagerRejectsUntrustedCertificate() {
        val chainPem = "$LEAF_PEM\n$INTERMEDIATE_PEM\n$ROOT_PEM"
        val pair = createCustomCaTrustManager(chainPem)
        assertNotNull(pair)

        val untrustedCert = parseX509Certificates(SELF_SIGNED_PEM).single()
        assertFailsWith<CertificateException> {
            pair.second.checkServerTrusted(arrayOf(untrustedCert), "RSA")
        }
    }

    private companion object {
        val ROOT_PEM = """
            -----BEGIN CERTIFICATE-----
            MIIDPTCCAiWgAwIBAgIUX8tWvoqdJU48ztZmYokecutKV5YwDQYJKoZIhvcNAQEL
            BQAwLTEZMBcGA1UEAwwQSG9tZSBMYWIgUm9vdCBDQTEQMA4GA1UECgwHSG9tZUxh
            YjAgFw0yNjEyMDMxODA4NTNaGA8yMDk1MDUxNTE4MDg1M1owLTEZMBcGA1UEAwwQ
            SG9tZSBMYWIgUm9vdCBDQTEQMA4GA1UECgwHSG9tZUxhYjCCASIwDQYJKoZIhvcN
            AQEBBQADggEPADCCAQoCggEBAKBIw3gsENwgVEcd3SFnYvtv5l4GRG9MvII8y2YD
            ZTzroJDXLRV7qQ+AoucAAWqGbOTJS9fErFDyjzFIT7kYkQFWtIaxG/4utl65z3LO
            oqPzGaQH/w5YwamlUC/HoZEyvJHtx4/0AvQ64Uxua+s+VkDsTTc+/exhCZXwkccr
            g4MvBwKwiC1KlyxWkkyjPqiTLGiyFxQMrDWHmV7/8TXpUh9ESEaETDnRdsPqQmrB
            tcSH/ljrYb0SEAfnAEjSl433De+QBPrn9di3PvqZQojY676xyNDjIFJrGditYlCk
            lBfOjv9dM/dhwpDj5NO+edZMBNwWLFK+i0jbmGGi8od71J8CAwEAAaNTMFEwHQYD
            VR0OBBYEFMav7I6y3p5bApPum1+5TC6tuMBRMB8GA1UdIwQYMBaAFMav7I6y3p5b
            ApPum1+5TC6tuMBRMA8GA1UdEwEB/wQFMAMBAf8wDQYJKoZIhvcNAQELBQADggEB
            AFXPPSlPltO/1wdlvq1GC4t09JEJqeY22kN8chW56UYBtbNcr5otoX7l8bbxM741
            BOeufjGpUrRHnrd5d7JFqmmClZpLc2e0epYcVcXa0HU5VV4/s9odYr70iKPSUMMb
            VK3uI+vAPyJllK7ZWoTHlFihqxYrfjgntOywVIqJ4ZoY1eHO1nmGjvOc78yGzNiJ
            WySzfDGTMrd8+rYSbkTZ2yaZIQJWx9hhqT0tCNAPI0D8B4OPXf/0VhnQ7Q7fWM0r
            kiKb6Hz8ZWaWD7JxfE9erXvAfOtymHa4qfpWbsVHmR2FQoOjr8gSBT04KiNpCO/H
            MdnqJs92nbxZLLEdZfeev7U=
            -----END CERTIFICATE-----
        """.trimIndent()

        val INTERMEDIATE_PEM = """
            -----BEGIN CERTIFICATE-----
            MIIDVTCCAj2gAwIBAgIUK/q8S0RYGA8rPPCg4TJUXQ/8I3EwDQYJKoZIhvcNAQEL
            BQAwLTEZMBcGA1UEAwwQSG9tZSBMYWIgUm9vdCBDQTEQMA4GA1UECgwHSG9tZUxh
            YjAgFw0yNjEyMDMxODA4NTNaGA8yMDk1MDUxNTE4MDg1M1owNTEhMB8GA1UEAwwY
            SG9tZSBMYWIgSW50ZXJtZWRpYXRlIENBMRAwDgYDVQQKDAdIb21lTGFiMIIBIjAN
            BgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAuwTs9eNwdE3vqe/wHb9rfdTQwWUK
            ru/mxKDPO2nhMxgpdLxDH9wgp/5sCn9ALvB00ls+fP3TNKRY4HjNUkJ7mygf/QER
            ueLE56CYdBdrqMdOKSlAQcko6BdjpNvQC+/tBnvzLGW4WWwaQytYwC26DHKbMH1/
            ZY7i0xXuN4XTJYvVT1ZkCHjEIZKfNWMuvqVVKD81QDqO56TnmU6hDqEw+s3d4ReT
            wWphQnUfSlee3wS/etw8nKHN8LcgVeDvBtgWCsH1iwO5O+k3K0QNLKLe0nk1M+EJ
            I77jy+QbEnlPqCaH7LJ1DQF98PeBnTN9wzr/tQq2TtqB+OE/gZ3Bsvy1lQIDAQAB
            o2MwYTAPBgNVHRMBAf8EBTADAQH/MA4GA1UdDwEB/wQEAwIBBjAdBgNVHQ4EFgQU
            xqZfQJ5vtf9D9R0jTCaDmkJvdJ4wHwYDVR0jBBgwFoAUxq/sjrLenlsCk+6bX7lM
            Lq24wFEwDQYJKoZIhvcNAQELBQADggEBAGB4iVqlEA4ot/mK0nJu36uIhJho03yc
            lMgo21+6csJCUNiDeJ1CVbGdDLFLHvsaXptX+E6xYQ3taAftEDiOIVIPSDW1etyq
            48D4YV5eb/gaK8FEIQkL1OOxrkscTcSWlPUfaqNwlMtnKlirm+ueiPGa2WzgOD7W
            HgHV4K8V1aPpPlneACd9Kn23a7ixEvjG+ypsHCXJjgmEXFqy7m7TgwsF65rM39bN
            voyoMQjfi8fgkfMN4G6Eq2lPqOTwilNsX8ugO38CxqbyNlhBJM756y4N+DbtnCmn
            C0uWB+mJUseZaKnHCh/yhXp/iC4q7tK4q/f6f6ES37XqqFZn76BGHDA=
            -----END CERTIFICATE-----
        """.trimIndent()

        val LEAF_PEM = """
            -----BEGIN CERTIFICATE-----
            MIIDgTCCAmmgAwIBAgIUJAYMfonXjrA0q/jlj50GtxIcFNIwDQYJKoZIhvcNAQEL
            BQAwNTEhMB8GA1UEAwwYSG9tZSBMYWIgSW50ZXJtZWRpYXRlIENBMRAwDgYDVQQK
            DAdIb21lTGFiMCAXDTI2MTIwMzE4MDg1M1oYDzIwOTUwNTE1MTgwODUzWjAbMRkw
            FwYDVQQDDBBzb25hcnIuaG9tZS5hcnBhMIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8A
            MIIBCgKCAQEAz1kcHHaQWo0LgM7MhVfBgCA0nasOBRSiysBGoyp9TV8utTwpjEzD
            44LGCKIrPB6EWeOTRtOhHq3HX6xa425oHAjKoc2RJXC7WqDzZa4S9e2PqGuWT4C9
            p0mo3HRnktuaTFLq1l457OYSnPe81jHeT0DaRXrkX/alwrS6ag4CNfZK86dNT/E7
            hmvK12EEfGDUjFUDzbmfaaefwRSm6Nl07eacDggGh2q2wf0XwY7JIf1yZViKt7+d
            9dKN1HGVh3+M52hUXnBfT5PvOG4JpXLGPqAuDfr+cpqgSnpdsAW0OFKxdb9xvQES
            ZxPJu/itwoBE6V8bxUG3s1BPThcH5Eg7JQIDAQABo4GgMIGdMAkGA1UdEwQCMAAw
            CwYDVR0PBAQDAgWgMBMGA1UdJQQMMAoGCCsGAQUFBwMBMC4GA1UdEQQnMCWCEHNv
            bmFyci5ob21lLmFycGGCCyouaG9tZS5hcnBhhwTAqAEyMB0GA1UdDgQWBBRGHsO3
            P3LOxNDkb3Z/MgfJ82JzbDAfBgNVHSMEGDAWgBTGpl9Anm+1/0P1HSNMJoOaQm90
            njANBgkqhkiG9w0BAQsFAAOCAQEAEhkRYIv4PwGA2cdn5vEhogekA/4x3n2pVn7J
            h9hsBh+NSAQEvoei1xtkBc6E6Z6yJ9knCd8x6e0MwKBuQ7T8V5HVgeOfMxSDh+uW
            9iFTu+RpEBfbpOU3XPlO9vvcOypSBwBn9RkeQrizihMJsRHlahf4K0hONE0s1ilm
            r4KuJwPb4/HJZwPLheW6ZqvmGNiLVbDI4VMQnLNN17qZkraQa1vZqZs/RLL/2won
            WNKMbMxBTbzxriz0q5qrIvT7RLCi2R7mM2Yku7YEmzFL9YY2v98hinZC4v3D8hJv
            LY226mUbH4BbiN/YwEP7R9flp2k3DfKRokUuufuYk/TqDpilIA==
            -----END CERTIFICATE-----
        """.trimIndent()

        val SELF_SIGNED_PEM = """
            -----BEGIN CERTIFICATE-----
            MIIDMDCCAhigAwIBAgIUVWTq/cXkD1aSfqW2W4OlRHO5O5MwDQYJKoZIhvcNAQEL
            BQAwFzEVMBMGA1UEAwwMcmFkYXJyLmxvY2FsMCAXDTI2MTIwMzE4MDg1NFoYDzIw
            OTUwNTE1MTgwODU0WjAXMRUwEwYDVQQDDAxyYWRhcnIubG9jYWwwggEiMA0GCSqG
            SIb3DQEBAQUAA4IBDwAwggEKAoIBAQDCroWR3NzGqgEbO/DybS/CmR1td9YshpiD
            1ic/rFrcEYDZTKAJF5loMXu+090jcktW0TqaHBazXtGXdEzg1CnS0dOVqsqfIsjy
            OpyrT7n4lee9TRvIcJREPKj/md2PHqFBBlAHqeqbvNp7vU8W1NolTI7JIm1SweHU
            /gjikdQWA+QpFeFhLM1+1ajemULawrnRhjckmzA5HxVi15QaqIL5rMOIF+qTni5Q
            POEIRcsLqqpuk1YcqJqfGgoGVMj8/iY/ayUgMy0SujO9Ai7fWPMQUjQfs4dhatD6
            MFzCyr1+vKFym89XQqCIJ+wdXQvt5p8dLor7ARic8747ga3PPHlnAgMBAAGjcjBw
            MB0GA1UdDgQWBBTTpODijtrLj1D87wQ/Y/gcMTTr4jAfBgNVHSMEGDAWgBTTpODi
            jtrLj1D87wQ/Y/gcMTTr4jAPBgNVHRMBAf8EBTADAQH/MB0GA1UdEQQWMBSCDHJh
            ZGFyci5sb2NhbIcECgAACjANBgkqhkiG9w0BAQsFAAOCAQEAwbs6eTvVpY+8dbVx
            Hzor/tqGkuRyyL8j4PM5kbNbkN3mXK3CEFqkZuyMo0FA9QxdL+Eqq4ecyOECbc58
            lOmPIeqBr8ITgj9NzB9yUIhWb4rBPqH5kYkrM/P78wYA2EfJ9X8HgFL+UI2h4seB
            SgYDTB5lSFyqw4RDNsPAHZUeWKfgWaZbQNN+5NSFcRsfW30UQCHNQUgkagIjzYBW
            mXrUdaPX/qUFc16J9xNiKQCMgomCYH2LzL2NpAvU4KtxLsu991hGzDAiKRbeJmiR
            kpiT6TsftmlxQdz43iYdPlm9lVETHY6gRdPAJLLLp5zpy3UsnLE/qBSsKIB75FkQ
            QuN8xQ==
            -----END CERTIFICATE-----
        """.trimIndent()
    }
}
