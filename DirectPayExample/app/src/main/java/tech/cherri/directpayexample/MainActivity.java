package tech.cherri.directpayexample;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.appcompat.app.AppCompatActivity;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import tech.cherri.tpdirect.api.TPDCard;
import tech.cherri.tpdirect.api.TPDCcv;
import tech.cherri.tpdirect.api.TPDCcvForm;
import tech.cherri.tpdirect.api.TPDCountryCode;
import tech.cherri.tpdirect.api.TPDCountryCodeInputMode;
import tech.cherri.tpdirect.api.TPDForm;
import tech.cherri.tpdirect.api.TPDLanguage;
import tech.cherri.tpdirect.api.TPDSetup;
import tech.cherri.tpdirect.callback.TPDCardGetPrimeSuccessCallback;
import tech.cherri.tpdirect.callback.TPDCcvFormUpdateListener;
import tech.cherri.tpdirect.callback.TPDCcvGetPrimeSuccessCallback;
import tech.cherri.tpdirect.callback.TPDFormUpdateListener;
import tech.cherri.tpdirect.callback.TPDGetPrimeFailureCallback;
import tech.cherri.tpdirect.callback.dto.TPDCardInfoDto;
import tech.cherri.tpdirect.callback.dto.TPDMerchantReferenceInfoDto;
import tech.cherri.tpdirect.model.TPDCcvStatus;
import tech.cherri.tpdirect.model.TPDStatus;


public class MainActivity extends AppCompatActivity implements View.OnClickListener {

    private static final String TAG = "MainActivity";
    private static final int REQUEST_READ_PHONE_STATE = 101;

    private TPDForm tpdForm;
    private TPDCcvForm tpdCcvForm;
    private TextView tvTips, tvStatus;
    private Button btnPay, btnGetDeviceId, btnGetCcvPrime;
    private TPDCard tpdCard;
    private TPDCcv tpdCcv;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        setupViews();

        Log.d(TAG, "SDK version is " + TPDSetup.getVersion());

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            requestPermissions();
        } else {
            startTapPaySetting();
        }
    }

    private void setupViews() {
        tvStatus = findViewById(R.id.tvStatus);
        tvTips = findViewById(R.id.tvTips);
        btnPay = findViewById(R.id.btnPay);
        btnPay.setOnClickListener(this);
        btnPay.setEnabled(false);

        btnGetCcvPrime = findViewById(R.id.btnGetCcvPrime);
        btnGetCcvPrime.setOnClickListener(v -> tpdCcv.getPrime());
        btnGetCcvPrime.setEnabled(false);
    }

    @RequiresApi(Build.VERSION_CODES.M)
    private void requestPermissions() {
        if (ContextCompat.checkSelfPermission(getApplicationContext(), Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
            Log.d(TAG, "PERMISSION IS ALREADY GRANTED");
            startTapPaySetting();
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.READ_PHONE_STATE}, REQUEST_READ_PHONE_STATE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_READ_PHONE_STATE) {
            if ((grantResults.length > 0) && (grantResults[0] == PackageManager.PERMISSION_GRANTED)) {
                Log.d(TAG, "PERMISSION_GRANTED");
            }
            startTapPaySetting();
        }
    }

    private void startTapPaySetting() {
        Log.d(TAG, "startTapPaySetting");

        // 1.Setup environment.
        TPDSetup.initInstance(getApplicationContext(), Constants.APP_ID, Constants.APP_KEY, Constants.SERVER_TYPE);

        // 2.Setup input form
        tpdForm = findViewById(R.id.tpdCardInputForm);

        // Demo: switch the country code field between DROPDOWN and INPUT
        Button btnCountryCodeModeToggle = findViewById(R.id.btnCountryCodeModeToggle);
        btnCountryCodeModeToggle.setText("國碼 " + tpdForm.getCountryCodeInputMode().name());
        btnCountryCodeModeToggle.setOnClickListener(v -> {
            TPDCountryCodeInputMode next = tpdForm.getCountryCodeInputMode() == TPDCountryCodeInputMode.DROPDOWN
                    ? TPDCountryCodeInputMode.INPUT : TPDCountryCodeInputMode.DROPDOWN;
            tpdForm.setCountryCodeInputMode(next);
            btnCountryCodeModeToggle.setText("國碼 " + next.name());
        });

        // Demo: choose the placeholder language: SYSTEM (default) / EN / ZH_TW
        // To set a default language for every form, call TPDSetup.setLanguage(TPDLanguage) before creating the form.
        Spinner spLanguage = findViewById(R.id.spLanguage);
        TPDLanguage[] languages = {TPDLanguage.SYSTEM, TPDLanguage.EN, TPDLanguage.ZH_TW};
        String[] languageLabels = new String[languages.length];
        for (int i = 0; i < languages.length; i++) {
            languageLabels[i] = "語系 " + languages[i].name();
        }
        ArrayAdapter<String> languageAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, languageLabels);
        languageAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spLanguage.setAdapter(languageAdapter);
        spLanguage.setSelection(java.util.Arrays.asList(languages).indexOf(tpdForm.getLanguage()), false);
        spLanguage.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                tpdForm.setLanguage(languages[position]);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        // custom country code list and default value ; omit to use the built-in list and 886
//        java.util.List<TPDCountryCode> countryCodes = new java.util.ArrayList<>();
//        countryCodes.add(new TPDCountryCode().setCountryName("Taiwan (台灣)").setCountryCode("886"));
//        countryCodes.add(new TPDCountryCode().setCountryName("Hong Kong (香港)").setCountryCode("852"));
//        countryCodes.add(new TPDCountryCode().setCountryName("Japan (日本)").setCountryCode("81"));
//        tpdForm.setCountryCodeList(countryCodes);
//        tpdForm.setDefaultCountryCode("852");
        // country code input mode : DROPDOWN (default) or INPUT (type the digits directly)
//        tpdForm.setCountryCodeInputMode(TPDCountryCodeInputMode.INPUT);

        // Cardholder info
        // Enable name_en
        tpdForm.setNameEnColumn(true);
        // Enable email
        tpdForm.setEmailColumn(true);
        // Enable country_code and phone_number
        tpdForm.setPhoneNumberColumn(true);

        // mask the fields after they are valid and lose focus
        tpdForm.setIsMaskCreditCardNumber(true);
        tpdForm.setMaskCreditCardNumberRange(6, 11);
        tpdForm.setIsMaskExpirationDate(true);
        tpdForm.setIsMaskCcv(true);
        tpdForm.setIsMaskNameEn(true);
        tpdForm.setIsMaskEmail(true);
        tpdForm.setIsMaskPhoneNumber(true);
        // disable system autofill if required
        tpdForm.setIsDisableAutofill(true);

        tpdForm.setTextErrorColor(Color.RED);
        tpdForm.setOnFormUpdateListener(new TPDFormUpdateListener() {
            @Override
            public void onFormUpdated(TPDStatus tpdStatus) {
                tvTips.setText("");
                if (tpdStatus.getCardNumberStatus() == TPDStatus.STATUS_ERROR) {
                    tvTips.setText("Invalid Card Number");
                } else if (tpdStatus.getExpirationDateStatus() == TPDStatus.STATUS_ERROR) {
                    tvTips.setText("Invalid Expiration Date");
                } else if (tpdStatus.getCcvStatus() == TPDStatus.STATUS_ERROR) {
                    tvTips.setText("Invalid CCV");
                }

                switch (tpdStatus.getNameEnStatus()) {
                    case TPDStatus.STATUS_OK:
                        Log.d(TAG, "NameEn Status = OK");
                        break;
                    case TPDStatus.STATUS_EMPTY:
                        Log.d(TAG, "NameEn Status = Empty");
                        break;
                    case TPDStatus.STATUS_ERROR:
                        Log.d(TAG, "NameEn Status = Error");
                        break;
                }
                switch (tpdStatus.getEmailStatus()) {
                    case TPDStatus.STATUS_OK:
                        Log.d(TAG, "Email Status = OK");
                        break;
                    case TPDStatus.STATUS_ERROR:
                        Log.d(TAG, "Email Status = Error");
                        break;
                }
                switch (tpdStatus.getCountryCodeStatus()) {
                    case TPDStatus.STATUS_OK:
                        Log.d(TAG, "CountryCode Status = OK");
                        break;
                    case TPDStatus.STATUS_ERROR:
                        Log.d(TAG, "CountryCode Status = Error");
                        break;
                }
                switch (tpdStatus.getPhoneNumberStatus()) {
                    case TPDStatus.STATUS_OK:
                        Log.d(TAG, "PhoneNumber Status = OK");
                        break;
                    case TPDStatus.STATUS_ERROR:
                        Log.d(TAG, "PhoneNumber Status = Error");
                        break;
                }

                btnPay.setEnabled(tpdStatus.isCanGetPrime());
            }
        });

        // 3.Setup TPDCard with form and callbacks.
        TPDCardGetPrimeSuccessCallback tpdCardGetPrimeSuccessCallback = new TPDCardGetPrimeSuccessCallback() {
            @Override
            public void onSuccess(String prime, TPDCardInfoDto cardInfo, String cardIdentifier, TPDMerchantReferenceInfoDto merchantReferenceInfo) {

                Log.d("TPDirect getPrime", "prime:  " + prime);
                Log.d("TPDirect getPrime", "cardInfo:  " + cardInfo);
                Log.d("TPDirect getPrime", "cardIdentifier:  " + cardIdentifier);
                Log.d("TPDirect getPrime", "merchantReferenceInfo:  " + merchantReferenceInfo);

                Toast.makeText(MainActivity.this, "Get Prime Success", Toast.LENGTH_SHORT).show();

                String resultStr = "prime is " + prime + "\n\n" +
                        "cardInfo is " + cardInfo + "\n\n" +
                        "cardIdentifier is " + cardIdentifier + "\n\n" +
                        "merchantReferenceInfo is " + merchantReferenceInfo + "\n\n" +
                        "Use below cURL to proceed the payment : \n"
                        + ApiUtil.generatePayByPrimeCURLForSandBox(prime, Constants.PARTNER_KEY,
                        Constants.MERCHANT_ID);

                tvStatus.setText(resultStr);
                Log.d(TAG, resultStr);

            }
        };
        TPDGetPrimeFailureCallback tpdGetPrimeFailureCallback = new TPDGetPrimeFailureCallback() {
            @Override
            public void onFailure(int status, String msg) {
                Log.d("TPDirect createToken", "failure: " + status + ": " + msg);
                Toast.makeText(MainActivity.this, "Create Token Failed\n" + status + ": " + msg, Toast.LENGTH_SHORT).show();
            }
        };

        tpdCard = TPDCard.setup(tpdForm)
                .onSuccessCallback(tpdCardGetPrimeSuccessCallback)
                .onFailureCallback(tpdGetPrimeFailureCallback);

        // For getDeviceId
        btnGetDeviceId = findViewById(R.id.btnGetDeviceId);
        btnGetDeviceId.setOnClickListener(this);

        // For getCcvPrime
        tpdCcvForm = findViewById(R.id.tpdCcvInputForm);
        tpdCcvForm.setTextErrorColor(Color.RED);
        tpdCcvForm.setOnFormUpdateListener(new TPDCcvFormUpdateListener() {
            @Override
            public void onFormUpdated(TPDCcvStatus tpdCcvStatus) {
                tvTips.setText("");
                if (tpdCcvStatus.getCcvStatus() == TPDCcvStatus.Status.ERROR) {
                    tvTips.setText("Invalid CCV");
                }
                btnGetCcvPrime.setEnabled(tpdCcvStatus.isCanGetPrime());
            }
        });

        TPDCcvGetPrimeSuccessCallback tpdCcvGetPrimeSuccessCallback = new TPDCcvGetPrimeSuccessCallback() {
            @Override
            public void onSuccess(String ccvPrime) {

                Log.d("TPDirect ccvPrime", "prime:  " + ccvPrime);

                Toast.makeText(MainActivity.this, "Get Ccv Prime Success", Toast.LENGTH_SHORT).show();

                String resultStr = "ccv prime is " + ccvPrime + "\n\n";

                tvStatus.setText(resultStr);
                Log.d(TAG, resultStr);
            }
        };
        TPDGetPrimeFailureCallback tpdGetCcvPrimeFailureCallback = new TPDGetPrimeFailureCallback() {
            @Override
            public void onFailure(int status, String msg) {
                Log.d("TPDirect Get Ccv Prime", "failure: " + status + ": " + msg);
                Toast.makeText(MainActivity.this, "Get Ccv Prime Failed\n" + status + ": " + msg, Toast.LENGTH_SHORT).show();
            }
        };

        tpdCcv = TPDCcv.setup(tpdCcvForm)
                .onSuccessCallback(tpdCcvGetPrimeSuccessCallback)
                .onFailureCallback(tpdGetCcvPrimeFailureCallback);
    }


    @Override
    public void onClick(View view) {
        // AGP 8+: R.id values are no longer constants, so switch/case cannot be used
        int id = view.getId();
        if (id == R.id.btnGetDeviceId) {
            // GetFraudId for PayByToken
            String deviceId = TPDSetup.getInstance(getApplicationContext()).getRbaDeviceId();
            Toast.makeText(this, "DeviceId is:" + deviceId, Toast.LENGTH_SHORT).show();
        } else if (id == R.id.btnPay) {
            // 4.Calling API for obtaining prime.
            if (tpdCard != null) {
                tpdCard.getPrime();
            }
        } else if (id == R.id.btnGetCcvPrime) {
            if (tpdCard != null) {
                tpdCard.getPrime();
            }
        }

    }


}
