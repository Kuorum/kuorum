package kuorum.captcha

import grails.transaction.Transactional
import org.codehaus.groovy.grails.commons.GrailsApplication
import groovyx.net.http.RESTClient
import kuorum.core.customDomain.CustomDomainResolver
import org.springframework.beans.factory.annotation.Value


class CaptchaService {

    GrailsApplication grailsApplication

    @Value('${recaptcha.providers.google.secretKey}')
    String RECAPTCHA_SECRET

    def verifyCaptcha(String responseCaptcha) {
        def isCaptchaVerified = false
        // Explicit comparison with true: if the config key is missing, the captcha is still verified (fail-safe for PRO)
        if (grailsApplication.config.kuorum.captcha.bypassVerification == true) {
            log.warn("Skipping CAPTCHA verification :: kuorum.captcha.bypassVerification=true")
            return true
        }
        if (!responseCaptcha) {
            return isCaptchaVerified
        }
        String secretKey = RECAPTCHA_SECRET
        String path = "/recaptcha/api/siteverify"
        def query = [secret: secretKey, response: responseCaptcha]
        RESTClient mailKuorumServices = new RESTClient("https://www.google.com")
        def response = mailKuorumServices.get(path: path,
                headers: ["User-Agent": "Kuorum Web"],
                query: query,
                requestContentType: groovyx.net.http.ContentType.JSON)

        log.info("Checking CAPTCHA :: Google response - ${response.data.hostname} || domain : ${CustomDomainResolver.domain}")

        if (response.data.hostname != CustomDomainResolver.domain) {
            log.info("invalid captcha domain")
        } else if (response.data.success) {
            isCaptchaVerified = true
        }
        return isCaptchaVerified

    }
}
