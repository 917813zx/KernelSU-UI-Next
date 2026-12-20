package com.example.execute;

import android.content.pm.PackageInfo;
import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.RemoteException;

import rikka.parcelablelist.ParcelableListSlice;

/**
 * Source implementation of the former IKsuInterface.aidl contract.
 *
 * Keep the descriptor and transaction order stable: both the service and client
 * use this Binder protocol, and getPackages must remain transaction 1 while
 * getUserIds remains transaction 2.
 */
public interface IKsuInterface extends IInterface {

    ParcelableListSlice<PackageInfo> getPackages(int flags) throws RemoteException;

    int[] getUserIds() throws RemoteException;

    abstract class Stub extends Binder implements IKsuInterface {
        private static final String DESCRIPTOR = "com.example.execute.IKsuInterface";
        private static final int TRANSACTION_getPackages = IBinder.FIRST_CALL_TRANSACTION;
        private static final int TRANSACTION_getUserIds = IBinder.FIRST_CALL_TRANSACTION + 1;

        public Stub() {
            attachInterface(this, DESCRIPTOR);
        }

        public static IKsuInterface asInterface(IBinder binder) {
            if (binder == null) {
                return null;
            }
            IInterface local = binder.queryLocalInterface(DESCRIPTOR);
            if (local instanceof IKsuInterface) {
                return (IKsuInterface) local;
            }
            return new Proxy(binder);
        }

        @Override
        public IBinder asBinder() {
            return this;
        }

        @Override
        public boolean onTransact(int code, Parcel data, Parcel reply, int flags)
                throws RemoteException {
            if (code == IBinder.INTERFACE_TRANSACTION) {
                if (reply != null) {
                    reply.writeString(DESCRIPTOR);
                }
                return true;
            }

            switch (code) {
                case TRANSACTION_getPackages: {
                    data.enforceInterface(DESCRIPTOR);
                    int requestFlags = data.readInt();
                    ParcelableListSlice<PackageInfo> result = getPackages(requestFlags);
                    if (reply == null) {
                        throw new RemoteException("Missing reply parcel for getPackages");
                    }
                    reply.writeNoException();
                    reply.writeTypedObject(result, Parcelable.PARCELABLE_WRITE_RETURN_VALUE);
                    return true;
                }
                case TRANSACTION_getUserIds: {
                    data.enforceInterface(DESCRIPTOR);
                    int[] result = getUserIds();
                    if (reply == null) {
                        throw new RemoteException("Missing reply parcel for getUserIds");
                    }
                    reply.writeNoException();
                    reply.writeIntArray(result);
                    return true;
                }
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static final class Proxy implements IKsuInterface {
            private final IBinder remote;

            Proxy(IBinder remote) {
                this.remote = remote;
            }

            @Override
            public IBinder asBinder() {
                return remote;
            }

            @SuppressWarnings("unchecked")
            @Override
            public ParcelableListSlice<PackageInfo> getPackages(int flags) throws RemoteException {
                Parcel data = Parcel.obtain();
                Parcel reply = Parcel.obtain();
                try {
                    data.writeInterfaceToken(DESCRIPTOR);
                    data.writeInt(flags);
                    if (!remote.transact(TRANSACTION_getPackages, data, reply, 0)) {
                        throw new RemoteException("getPackages transaction is not implemented");
                    }
                    reply.readException();
                    Object result = reply.readTypedObject(ParcelableListSlice.CREATOR);
                    if (result == null) {
                        throw new RemoteException("getPackages returned a null result");
                    }
                    return (ParcelableListSlice<PackageInfo>) result;
                } finally {
                    reply.recycle();
                    data.recycle();
                }
            }

            @Override
            public int[] getUserIds() throws RemoteException {
                Parcel data = Parcel.obtain();
                Parcel reply = Parcel.obtain();
                try {
                    data.writeInterfaceToken(DESCRIPTOR);
                    if (!remote.transact(TRANSACTION_getUserIds, data, reply, 0)) {
                        throw new RemoteException("getUserIds transaction is not implemented");
                    }
                    reply.readException();
                    int[] result = reply.createIntArray();
                    return result != null ? result : new int[0];
                } finally {
                    reply.recycle();
                    data.recycle();
                }
            }
        }
    }
}
