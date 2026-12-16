package tech.cherri.cardholderexample;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import tech.cherri.tpdirect.api.TPDCardHolder;
import tech.cherri.tpdirect.api.TPDCardholderForm;
import tech.cherri.tpdirect.api.TPDCountryCode;
import tech.cherri.tpdirect.api.TPDCountryCodeInputMode;
import tech.cherri.tpdirect.api.TPDLanguage;
import tech.cherri.tpdirect.api.TPDSetup;
import tech.cherri.tpdirect.callback.TPDGetCardHolderPrimeFailureCallback;
import tech.cherri.tpdirect.callback.TPDGetCardHolerPrimeSuccessCallback;
import tech.cherri.tpdirect.model.TPDStatus;


public class DirectPayCardHolderActivity extends AppCompatActivity implements View.OnClickListener {

    private static final String TAG = DirectPayCardHolderActivity.class.getSimpleName();

    private TPDCardHolder tpdCardHolder;
    private TPDCardholderForm tpdCardholderForm;

    private Button btnGetCardHolderPrime;
    private TextView tvGetPrimeResultState;
    private CheckBox cbEmailToggle, cbPhoneNumberToggle;
    private AlertDialog loadingDialog;

    private boolean isTPDCardholderFormReadyToPay = false;
    private String prime;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_direct_pay_card_holder);

        // Setup environment
        TPDSetup.initInstance(getApplicationContext(), Constants.APP_ID, Constants.APP_KEY, Constants.SERVER_TYPE);

        this.setupView();

        this.setupListener();
    }

    private void setupView() {
        tpdCardholderForm = findViewById(R.id.tpdCardholderForm);
        // Demo: switch the country code field between DROPDOWN and INPUT
        Button btnCountryCodeModeToggle = findViewById(R.id.btnCountryCodeModeToggle);
        btnCountryCodeModeToggle.setText("國碼 " + tpdCardholderForm.getCountryCodeInputMode().name());
        btnCountryCodeModeToggle.setOnClickListener(v -> {
            TPDCountryCodeInputMode next = tpdCardholderForm.getCountryCodeInputMode() == TPDCountryCodeInputMode.DROPDOWN
                    ? TPDCountryCodeInputMode.INPUT : TPDCountryCodeInputMode.DROPDOWN;
            tpdCardholderForm.setCountryCodeInputMode(next);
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
        spLanguage.setSelection(java.util.Arrays.asList(languages).indexOf(tpdCardholderForm.getLanguage()), false);
        spLanguage.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                tpdCardholderForm.setLanguage(languages[position]);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        btnGetCardHolderPrime = findViewById(R.id.btnGetCardHolderPrime);
        btnGetCardHolderPrime.setOnClickListener(this);
        btnGetCardHolderPrime.setEnabled(false);
        tvGetPrimeResultState = findViewById(R.id.tvGetPrimeResultState);
        cbEmailToggle = findViewById(R.id.cbEmailToggle);
        cbPhoneNumberToggle = findViewById(R.id.cbPhoneNumberToggle);

        cbEmailToggle.setChecked(true);
        cbPhoneNumberToggle.setChecked(true);

        // (Option) Enable email
//        tpdCardholderForm.setEmailColumn(true);
        // (Option) Enable country code and phone number
//        tpdCardholderForm.setPhoneNumberColumn(true);

        // custom country code list and default value ; omit to use the built-in list and 886
//        java.util.List<TPDCountryCode> countryCodes = new java.util.ArrayList<>();
//        countryCodes.add(new TPDCountryCode().setCountryName("Taiwan (台灣)").setCountryCode("886"));
//        countryCodes.add(new TPDCountryCode().setCountryName("Hong Kong (香港)").setCountryCode("852"));
//        countryCodes.add(new TPDCountryCode().setCountryName("Japan (日本)").setCountryCode("81"));
//        tpdCardholderForm.setCountryCodeList(countryCodes);
//        tpdCardholderForm.setDefaultCountryCode("852");
        // country code input mode : DROPDOWN (default) or INPUT (type the digits directly)
//        tpdCardholderForm.setCountryCodeInputMode(TPDCountryCodeInputMode.INPUT);

        // MAS 4.1.2.3.13 : mask the fields after they are valid and lose focus
        tpdCardholderForm.setIsMaskNameEn(true);
        tpdCardholderForm.setIsMaskEmail(true);
        tpdCardholderForm.setIsMaskPhoneNumber(true);
        // disable system autofill if required
        tpdCardholderForm.setIsDisableAutofill(true);
    }

    private void setupListener() {

        TPDGetCardHolerPrimeSuccessCallback tpdGetCardHolerPrimeSuccessCallback = (prime) -> {
            this.dismissLoadingDialog();
            this.prime = prime;
            Log.d(TAG, "prime:  " + prime);

            String resultStr = "Your prime is " + prime;
            tvGetPrimeResultState.setText(resultStr);
            Log.d(TAG, resultStr);

        };

        TPDGetCardHolderPrimeFailureCallback tpdGetCardHolderPrimeFailureCallback = (status, reportMsg) -> {
            this.dismissLoadingDialog();
            String failText = "failure: " + status + reportMsg;
            Log.d(TAG, failText);
            tvGetPrimeResultState.setText(failText);
        };

        tpdCardholderForm.setTextErrorColor(Color.RED);
        tpdCardholderForm.setOnFormUpdateListener(tpdStatus -> {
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

            Log.d(TAG, "status error = " + tpdStatus.isHasAnyError());

            tvGetPrimeResultState.setText("");

            // Cardholder info
            if (tpdStatus.getNameEnStatus() == TPDStatus.STATUS_ERROR) {
                tvGetPrimeResultState.setText("Invalid English Name");
            }
            if (tpdStatus.getEmailStatus() == TPDStatus.STATUS_ERROR) {
                tvGetPrimeResultState.setText("Invalid Email");
            }
            if (tpdStatus.getCountryCodeStatus() == TPDStatus.STATUS_ERROR) {
                tvGetPrimeResultState.setText("Invalid Country Code");
            }
            if (tpdStatus.getPhoneNumberStatus() == TPDStatus.STATUS_ERROR) {
                tvGetPrimeResultState.setText("Invalid Phone Number");
            }

            isTPDCardholderFormReadyToPay = tpdStatus.isCanGetCardHolderPrime();
            Log.d(TAG, "isTPDCardholderFormReadyToPay = " + isTPDCardholderFormReadyToPay);

            btnGetCardHolderPrime.setEnabled(isTPDCardholderFormReadyToPay);
        });

        cbEmailToggle.setOnCheckedChangeListener((buttonView, isChecked) -> {
            tpdCardholderForm.setEmailColumn(isChecked);
        });

        cbPhoneNumberToggle.setOnCheckedChangeListener((buttonView, isChecked) -> {
            tpdCardholderForm.setPhoneNumberColumn(isChecked);
        });

        // Setup TPDCardHolder
        tpdCardHolder = TPDCardHolder.setup(tpdCardholderForm)
                .onSuccessCallback(tpdGetCardHolerPrimeSuccessCallback)
                .onFailureCallback(tpdGetCardHolderPrimeFailureCallback);;
    }

    @Override
    public void onClick(View v) {
        // AGP 8+: R.id values are no longer constants, so switch/case cannot be used
        if (v.getId() == R.id.btnGetCardHolderPrime) {
            this.showLoadingDialog(this);
            tpdCardHolder.getPrime();
        }
    }

    /**
     * Dialog progressbar
     */
    private void showLoadingDialog(Context context) {
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_progress, null);
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setView(view);
        builder.setCancelable(false);
        loadingDialog = builder.create();
        loadingDialog.show();
    }

    private void dismissLoadingDialog() {
        if (loadingDialog != null && loadingDialog.isShowing()) {
            loadingDialog.dismiss();
        }
    }

}